package ru.sandevistan;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MaxTacManager {
    private static final Map<UUID, Integer> CIVILIAN_KILLS = new HashMap<>();
    private static final Map<UUID, Long> LAST_KILL_MS = new HashMap<>();
    private static final Map<UUID, Long> PENDING_DROP_MS = new HashMap<>();
    private static final Map<UUID, UUID> CALLER_VILLAGER_UUID = new HashMap<>();
    private static final Map<UUID, Long> LAST_DISPATCH_MS = new HashMap<>();

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(entity instanceof VillagerEntity) && !(entity instanceof RipperdocEntity)) return;
            if (!(damageSource.getAttacker() instanceof ServerPlayerEntity player)) return;

            long now = System.currentTimeMillis();
            UUID id = player.getUuid();
            long last = LAST_KILL_MS.getOrDefault(id, 0L);
            int kills = (now - last > 60000L) ? 1 : CIVILIAN_KILLS.getOrDefault(id, 0) + 1;
            CIVILIAN_KILLS.put(id, kills);
            LAST_KILL_MS.put(id, now);

            if (kills >= 3) {
                CIVILIAN_KILLS.put(id, 0);
                alertWitnessesAndSchedule(player, now);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(MaxTacManager::tick);
    }

    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("maxtac")
            .requires(src -> src.hasPermissionLevel(2))
            .then(CommandManager.literal("spawn")
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    deploySquad(p);
                    return 1;
                }))
        );
    }
    private static void tick(MinecraftServer server) {
        long now = System.currentTimeMillis();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            UUID id = p.getUuid();

            if (SandevistanMod.isCyberpsychosisActive(p) && p.getWorld().getTime() % 40 == 0) {
                alertWitnessesAndSchedule(p, now);
            }

            Long dropAt = PENDING_DROP_MS.get(id);
            if (dropAt != null && now >= dropAt) {
                PENDING_DROP_MS.remove(id);
                UUID callerId = CALLER_VILLAGER_UUID.remove(id);
                if (callerId != null) {
                    Entity caller = p.getServerWorld().getEntity(callerId);
                    if (caller != null) {
                        caller.setCustomName(null);
                        caller.setCustomNameVisible(false);
                    }
                }
                deploySquad(p);
            }
        }
    }

    private static void alertWitnessesAndSchedule(ServerPlayerEntity player, long now) {
        UUID id = player.getUuid();
        if (PENDING_DROP_MS.containsKey(id)) return;
        if (now - LAST_DISPATCH_MS.getOrDefault(id, 0L) < 45000L) return;

        ServerWorld world = player.getServerWorld();
        Box box = player.getBoundingBox().expand(22.0);
        List<VillagerEntity> witnesses = world.getEntitiesByClass(VillagerEntity.class, box,
            v -> v.isAlive() && v.canSee(player));

        if (witnesses.isEmpty()) return;

        VillagerEntity caller = witnesses.get(0);
        caller.setCustomName(Text.translatable("entity.sandevistan.witness_calling"));
        caller.setCustomNameVisible(true);
        CALLER_VILLAGER_UUID.put(id, caller.getUuid());

        Vec3d fleeDir = caller.getPos().subtract(player.getPos()).normalize().multiply(16.0);
        caller.getNavigation().startMovingTo(caller.getX() + fleeDir.x, caller.getY(), caller.getZ() + fleeDir.z, 1.35);

        world.playSound(null, caller.getBlockPos(), SandevistanMod.RINGTONE, SoundCategory.NEUTRAL, 1.0f, 1.25f);
        player.sendMessage(Text.translatable("msg.sandevistan.maxtac_called"), false);

        PENDING_DROP_MS.put(id, now + 4500L);
        LAST_DISPATCH_MS.put(id, now);
    }

    public static void deploySquad(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        ServerPlayNetworking.send(player, new MaxTacLandingPayload(1800));

        player.playSoundToPlayer(SandevistanMod.MAXTAC_SIREN, SoundCategory.MASTER, 1.0f, 1.0f);
        player.playSoundToPlayer(SandevistanMod.MAXTAC_LAND, SoundCategory.MASTER, 1.0f, 1.0f);
        player.sendMessage(Text.translatable("msg.sandevistan.maxtac_deployed"), false);

        for (int i = 0; i < 3; i++) {
            double angle = (Math.PI * 2.0 / 3.0) * i + world.random.nextDouble() * 0.4;
            int sx = player.getBlockX() + (int) Math.round(Math.cos(angle) * 7.0);
            int sz = player.getBlockZ() + (int) Math.round(Math.sin(angle) * 7.0);
            int sy = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, sx, sz);
            if (Math.abs(sy - player.getBlockY()) > 8) sy = player.getBlockY();

            MaxTacEntity trooper = SandevistanMod.MAXTAC_ENTITY.create(world);
            if (trooper == null) continue;
            trooper.refreshPositionAndAngles(sx + 0.5, sy + 2.5, sz + 0.5, world.random.nextFloat() * 360f, 0f);
            trooper.equipWeapon();
            trooper.setPersistent();
            trooper.setTarget(player);
            world.spawnEntity(trooper);

            world.spawnParticles(ParticleTypes.CLOUD, sx + 0.5, sy + 0.3, sz + 0.5, 18, 0.7, 0.3, 0.7, 0.08);
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, sx + 0.5, sy + 0.8, sz + 0.5, 22, 0.6, 0.6, 0.6, 0.15);
        }
    }
}
