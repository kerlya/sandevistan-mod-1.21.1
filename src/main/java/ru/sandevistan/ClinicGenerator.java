package ru.sandevistan;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public final class ClinicGenerator {
    private static final Random RNG = new Random();
    private static final Set<Long> PROCESSED_VILLAGES = new HashSet<>();
    private static final List<BlockPos> CLINIC_LOCATIONS = new ArrayList<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 60 != 0) return;
            ServerWorld world = server.getWorld(World.OVERWORLD);
            if (world == null) return;

            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                if (p.getWorld() != world) continue;
                BlockPos villagePos = world.locateStructure(StructureTags.VILLAGE, p.getBlockPos(), 10, false);
                if (villagePos == null) continue;

                long vKey = (((long) (villagePos.getX() >> 5)) << 32) ^ ((villagePos.getZ() >> 5) & 0xffffffffL);
                if (PROCESSED_VILLAGES.contains(vKey)) continue;

                if (villagePos.getSquaredDistance(p.getBlockPos()) > 160 * 160) continue;

                BlockPos site = findFlatDrySpotNear(world, villagePos, 24, 58);
                if (site == null) continue;

                PROCESSED_VILLAGES.add(vKey);

                if (!world.getEntitiesByClass(RipperdocEntity.class, new Box(site).expand(64.0), e -> true).isEmpty()) {
                    continue;
                }

                buildClinic(world, site);

                BlockPos streetDrop = findFlatDrySpotNear(world, villagePos, 6, 22);
                if (streetDrop != null && streetDrop.getSquaredDistance(site) > 100) {
                    world.setBlockState(streetDrop, SandevistanMod.DROP_POINT.getDefaultState().with(DropPointBlock.FACING, Direction.SOUTH), 3);
                    DropPointManager.registerLocation(streetDrop);
                }
            }
        });
    }

    private static BlockPos findFlatDrySpotNear(ServerWorld world, BlockPos origin, int minR, int maxR) {
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = RNG.nextDouble() * Math.PI * 2.0;
            int dist = minR + RNG.nextInt(Math.max(1, maxR - minR));
            int bx = origin.getX() + (int) Math.round(Math.cos(angle) * dist);
            int bz = origin.getZ() + (int) Math.round(Math.sin(angle) * dist);

            if (!world.isChunkLoaded(bx >> 4, bz >> 4)) continue;
            int by = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            if (by <= world.getSeaLevel() + 1 || by > 160) continue;

            BlockPos candidate = new BlockPos(bx, by, bz);
            var biome = world.getBiome(candidate);
            if (biome.isIn(BiomeTags.IS_OCEAN) || biome.isIn(BiomeTags.IS_RIVER)) continue;

            boolean ok = true;
            for (int dx = -4; dx <= 4; dx += 4) {
                for (int dz = -4; dz <= 4; dz += 4) {
                    int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, bx + dx, bz + dz);
                    if (Math.abs(y - by) > 2) { ok = false; break; }
                    BlockPos ground = new BlockPos(bx + dx, y - 1, bz + dz);
                    if (!world.getFluidState(ground).isEmpty() || !world.getFluidState(ground.up()).isEmpty()) { ok = false; break; }
                    if (!world.getBlockState(ground).isSolidBlock(world, ground)) { ok = false; break; }
                }
                if (!ok) break;
            }
            if (ok) return candidate;
        }
        return null;
    }
    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("clinic")
            .requires(src -> src.hasPermissionLevel(2))
            .then(CommandManager.literal("spawn")
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    BlockPos pos = p.getBlockPos().offset(p.getHorizontalFacing(), 6);
                    buildClinic(p.getServerWorld(), pos);
                    p.sendMessage(Text.translatable("msg.sandevistan.clinic.spawned"), false);
                    return 1;
                }))
            .then(CommandManager.literal("locate")
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    if (CLINIC_LOCATIONS.isEmpty()) {
                        p.sendMessage(Text.literal("§c[КЛИНИКА]: Клиники у деревень пока не обнаружены. Подойдите к деревне или используйте /clinic spawn."), false);
                        return 0;
                    }
                    BlockPos pPos = p.getBlockPos();
                    BlockPos best = null;
                    double bestDistSq = Double.MAX_VALUE;
                    for (BlockPos c : CLINIC_LOCATIONS) {
                        double dSq = c.getSquaredDistance(pPos);
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            best = c;
                        }
                    }
                    int dist = (int) Math.sqrt(bestDistSq);
                    String strCoords = best.getX() + " " + (best.getY() + 1) + " " + best.getZ();
                    String tpCmd = "/tp @s " + strCoords;
                    Text coords = Text.literal("§a[" + strCoords + "]")
                        .styled(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, tpCmd))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal("Нажмите для телепортации")))
                            .withFormatting(Formatting.UNDERLINE));
                    p.sendMessage(Text.literal("§b[КЛИНИКА]: §eБлижайшая клиника у деревни на ").append(coords).append(Text.literal(" §7(" + dist + "м)")), false);
                    return 1;
                })));
    }

    public static void buildClinic(ServerWorld world, BlockPos center) {
        CLINIC_LOCATIONS.add(center);
        int cx = center.getX();
        int cy = center.getY();
        int cz = center.getZ();

        BlockState floorMat = Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState();
        BlockState subMat = Blocks.BLACKSTONE.getDefaultState();
        BlockState wallDark = Blocks.BLACK_CONCRETE.getDefaultState();
        BlockState wallGray = Blocks.GRAY_CONCRETE.getDefaultState();
        BlockState trimCyan = Blocks.CYAN_TERRACOTTA.getDefaultState();
        BlockState neonLight = Blocks.SEA_LANTERN.getDefaultState();
        BlockState bars = Blocks.IRON_BARS.getDefaultState();
        BlockState glass = Blocks.TINTED_GLASS.getDefaultState();

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -3; dy <= -1; dy++) {
                    world.setBlockState(new BlockPos(cx + dx, cy + dy, cz + dz), subMat, 3);
                }
                world.setBlockState(new BlockPos(cx + dx, cy, cz + dz), floorMat, 3);
                for (int dy = 1; dy <= 5; dy++) {
                    world.setBlockState(new BlockPos(cx + dx, cy + dy, cz + dz), Blocks.AIR.getDefaultState(), 3);
                }
            }
        }

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean isEdgeX = (dx == -4 || dx == 4);
                boolean isEdgeZ = (dz == -4 || dz == 4);
                if (!isEdgeX && !isEdgeZ) continue;

                boolean isCorner = isEdgeX && isEdgeZ;
                for (int dy = 1; dy <= 4; dy++) {
                    BlockPos p = new BlockPos(cx + dx, cy + dy, cz + dz);
                    if (isCorner) {
                        world.setBlockState(p, dy == 3 ? neonLight : trimCyan, 3);
                    } else if (dy == 1 || dy == 4) {
                        world.setBlockState(p, wallDark, 3);
                    } else if ((dx == 0 || dz == 0) && dy == 2) {
                        world.setBlockState(p, glass, 3);
                    } else if ((Math.abs(dx) == 2 || Math.abs(dz) == 2) && dy == 2) {
                        world.setBlockState(p, bars, 3);
                    } else {
                        world.setBlockState(p, wallGray, 3);
                    }
                }
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                BlockPos roofPos = new BlockPos(cx + dx, cy + 5, cz + dz);
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && (dx == 0 || dz == 0)) {
                    world.setBlockState(roofPos, neonLight, 3);
                } else {
                    world.setBlockState(roofPos, Blocks.POLISHED_BLACKSTONE_SLAB.getDefaultState(), 3);
                }
            }
        }

        world.setBlockState(new BlockPos(cx, cy + 1, cz + 4), Blocks.IRON_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH).with(DoorBlock.HALF, DoubleBlockHalf.LOWER), 3);
        world.setBlockState(new BlockPos(cx, cy + 2, cz + 4), Blocks.IRON_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH).with(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
        world.setBlockState(new BlockPos(cx, cy, cz + 5), floorMat, 3);
        world.setBlockState(new BlockPos(cx, cy + 1, cz + 5), Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE.getDefaultState(), 3);
        world.setBlockState(new BlockPos(cx, cy + 1, cz + 3), Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE.getDefaultState(), 3);
        world.setBlockState(new BlockPos(cx, cy + 3, cz + 5), Blocks.SOUL_LANTERN.getDefaultState(), 3);

        world.setBlockState(new BlockPos(cx, cy + 1, cz - 1), Blocks.SMOOTH_QUARTZ_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH), 3);
        world.setBlockState(new BlockPos(cx, cy + 1, cz - 2), Blocks.SMOOTH_QUARTZ_SLAB.getDefaultState(), 3);
        world.setBlockState(new BlockPos(cx - 2, cy + 1, cz - 2), Blocks.CRAFTING_TABLE.getDefaultState(), 3);
        world.setBlockState(new BlockPos(cx + 2, cy + 1, cz - 2), Blocks.BREWING_STAND.getDefaultState(), 3);
        world.setBlockState(new BlockPos(cx + 2, cy + 2, cz - 2), Blocks.SOUL_LANTERN.getDefaultState(), 3);

        BlockPos chestPos = new BlockPos(cx - 2, cy + 1, cz + 2);
        world.setBlockState(chestPos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, Direction.EAST), 3);
        if (world.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setStack(0, new ItemStack(Items.IRON_INGOT, 4 + RNG.nextInt(5)));
            chest.setStack(1, new ItemStack(Items.COPPER_INGOT, 3 + RNG.nextInt(4)));
            chest.setStack(2, new ItemStack(Items.REDSTONE, 4 + RNG.nextInt(6)));
            chest.setStack(3, new ItemStack(Items.GOLDEN_APPLE, 1));
        }

        BlockPos dropPos = new BlockPos(cx + 3, cy + 1, cz + 3);
        world.setBlockState(dropPos, SandevistanMod.DROP_POINT.getDefaultState().with(DropPointBlock.FACING, Direction.WEST), 3);
        DropPointManager.registerLocation(dropPos);

        RipperdocEntity doc = new RipperdocEntity(SandevistanMod.RIPPERDOC_ENTITY, world);
        BlockPos home = new BlockPos(cx, cy + 1, cz);
        doc.refreshPositionAndAngles(cx + 0.5, cy + 1.0, cz + 0.5, 0.0f, 0.0f);
        doc.setHomePos(home);

        int nameIdx = RNG.nextInt(8);
        Text docName = Text.literal("[")
            .append(Text.translatable("entity.sandevistan.ripperdoc.tag"))
            .append("] ")
            .formatted(Formatting.AQUA)
            .append(Text.translatable("entity.sandevistan.ripperdoc.name." + nameIdx).formatted(Formatting.WHITE));

        doc.setCustomName(docName);
        doc.setCustomNameVisible(true);
        world.spawnEntity(doc);
    }
}
