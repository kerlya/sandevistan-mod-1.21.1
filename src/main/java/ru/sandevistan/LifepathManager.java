package ru.sandevistan;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LifepathManager {
    public record TraitDef(String id, int cost, boolean positive) {}

    public static final List<TraitDef> ALL_TRAITS = List.of(
        new TraitDef("cold_blooded", -4, true),
        new TraitDef("iron_nerves", -4, true),
        new TraitDef("thick_skinned", -4, true),
        new TraitDef("chrome_enthusiast", -3, true),
        new TraitDef("tough", -3, true),
        new TraitDef("self_taught", -3, true),
        new TraitDef("night_owl", -2, true),
        new TraitDef("athlete", -2, true),
        new TraitDef("lucky", -2, true),
        new TraitDef("fast_metabolism", -2, true),
        new TraitDef("street_brawler", -2, true),
        new TraitDef("scavenger_pro", -2, true),

        new TraitDef("weak_nerves", 4, false),
        new TraitDef("fragile", 4, false),
        new TraitDef("chrome_intolerance", 3, false),
        new TraitDef("clumsy_shooter", 3, false),
        new TraitDef("unlucky", 3, false),
        new TraitDef("debtor", 2, false),
        new TraitDef("slow_metabolism", 2, false),
        new TraitDef("heavy_footed", 2, false),
        new TraitDef("soft_touch", 2, false),
        new TraitDef("photophobia", 2, false),
        new TraitDef("slow_learner", 1, false),
        new TraitDef("brittle_bones", 1, false)
    );

    private static final Map<String, String> CONFLICTS = Map.ofEntries(
        Map.entry("cold_blooded", "clumsy_shooter"),
        Map.entry("clumsy_shooter", "cold_blooded"),
        Map.entry("iron_nerves", "weak_nerves"),
        Map.entry("weak_nerves", "iron_nerves"),
        Map.entry("chrome_enthusiast", "chrome_intolerance"),
        Map.entry("chrome_intolerance", "chrome_enthusiast"),
        Map.entry("tough", "fragile"),
        Map.entry("fragile", "tough"),
        Map.entry("self_taught", "slow_learner"),
        Map.entry("slow_learner", "self_taught"),
        Map.entry("athlete", "heavy_footed"),
        Map.entry("heavy_footed", "athlete"),
        Map.entry("lucky", "unlucky"),
        Map.entry("unlucky", "lucky"),
        Map.entry("fast_metabolism", "slow_metabolism"),
        Map.entry("slow_metabolism", "fast_metabolism"),
        Map.entry("street_brawler", "soft_touch"),
        Map.entry("soft_touch", "street_brawler")
    );

    public static String getConflict(String id) {
        return CONFLICTS.getOrDefault(id, "");
    }

    public static int getItemCapacityCost(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        if (stack.isOf(SandevistanMod.SANDEVISTAN)) return 6;
        if (stack.isOf(SandevistanMod.METAL_ARMS)) return 4;
        if (stack.isOf(SandevistanMod.KIROSHI_MK1)) return 3;
        return 2;
    }

    public static int getUsedCyberwareCapacity(ServerPlayerEntity p) {
        if (p.getServer() == null) return 0;
        var slots = CyberwareStorage.get(p.getServer()).getSlots(p.getUuid());
        int total = 0;
        for (int i = 0; i < slots.size(); i++) {
            total += getItemCapacityCost(slots.get(i));
        }
        return total;
    }

    public static int getMaxCyberwareCapacity(ServerPlayerEntity p) {
        if (p.getServer() == null) return 10;
        CyberwareStorage st = CyberwareStorage.get(p.getServer());
        int lvl = st.getLevel(p.getUuid());
        int cap = 10 + Math.max(0, lvl - 1) * 2;
        if (st.hasTrait(p.getUuid(), "chrome_enthusiast")) cap += 4;
        if (st.hasTrait(p.getUuid(), "chrome_intolerance")) cap -= 4;
        return Math.max(4, cap);
    }

    public static int getBasePoints(String lifepath) {
        return switch (lifepath) {
            case "nomad" -> 4;
            case "streetkid" -> 2;
            case "corpo" -> 0;
            default -> 0;
        };
    }

    public static TraitDef getTrait(String id) {
        for (TraitDef t : ALL_TRAITS) {
            if (t.id().equals(id)) return t;
        }
        return null;
    }

    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("lifepath")
            .then(CommandManager.literal("info")
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    String lp = CyberwareStorage.get(p.getServer()).getLifepath(p.getUuid());
                    if (lp.isEmpty()) {
                        p.sendMessage(Text.translatable("msg.sandevistan.lifepath.none"), false);
                    } else {
                        p.sendMessage(Text.translatable("msg.sandevistan.lifepath.current", Text.translatable("lifepath.sandevistan." + lp + ".name")), false);
                    }
                    return 1;
                }))
            .then(CommandManager.literal("reset")
                .requires(src -> src.hasPermissionLevel(2))
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    CyberwareStorage st = CyberwareStorage.get(p.getServer());
                    st.setLifepath(p.getUuid(), "");
                    st.setTraitsJoined(p.getUuid(), "");
                    applyNamePrefix(p, "");
                    FixerContractManager.syncPlayer(p);
                    p.sendMessage(Text.translatable("msg.sandevistan.lifepath.reset"), false);
                    return 1;
                }))
        );
    }
    public static void handleSelect(ServerPlayerEntity p, String lifepath, String traitsJoined) {
        if (p.getServer() == null) return;
        if (!"nomad".equals(lifepath) && !"streetkid".equals(lifepath) && !"corpo".equals(lifepath)) return;

        CyberwareStorage st = CyberwareStorage.get(p.getServer());
        if (!st.getLifepath(p.getUuid()).isEmpty()) return;

        Set<String> validTraits = new LinkedHashSet<>();
        int points = getBasePoints(lifepath);
        if (traitsJoined != null && !traitsJoined.isEmpty()) {
            for (String raw : traitsJoined.split(",")) {
                TraitDef def = getTrait(raw.trim());
                if (def != null) {
                    String conflict = getConflict(def.id());
                    if (!conflict.isEmpty() && validTraits.contains(conflict)) continue;
                    if (validTraits.add(def.id())) {
                        points += def.cost();
                    }
                }
            }
        }
        if (points < 0) return;

        st.setLifepath(p.getUuid(), lifepath);
        st.setTraitsJoined(p.getUuid(), String.join(",", validTraits));

        boolean isDebtor = validTraits.contains("debtor");
        switch (lifepath) {
            case "nomad" -> {
                st.setStartingBalance(p.getUuid(), isDebtor ? 0L : 350L, "NOMAD");
                giveItem(p, new ItemStack(SandevistanMod.KIROSHI_MK1));
            }
            case "streetkid" -> {
                st.setStartingBalance(p.getUuid(), isDebtor ? 0L : 500L, "STREETKID");
                giveItem(p, new ItemStack(SandevistanMod.LEAD_PIPE));
            }
            case "corpo" -> {
                st.setStartingBalance(p.getUuid(), isDebtor ? 0L : 1200L, "CORPO");
                ItemStack smg = new ItemStack(SandevistanMod.SARATOGA_M221);
                SaratogaItem.setAmmo(smg, SaratogaItem.MAX_AMMO);
                giveItem(p, smg);
                giveItem(p, new ItemStack(SandevistanMod.SMG_AMMO, 64));
            }
        }

        applyNamePrefix(p, lifepath);
        p.playSoundToPlayer(SandevistanMod.GOOD_MORNING_NC, SoundCategory.MASTER, 1.0f, 1.0f);
        p.sendMessage(Text.translatable("msg.sandevistan.lifepath.chosen", Text.translatable("lifepath.sandevistan." + lifepath + ".name")), false);
        FixerContractManager.syncPlayer(p);
    }

    private static void giveItem(ServerPlayerEntity p, ItemStack stack) {
        if (!p.getInventory().insertStack(stack)) {
            p.dropItem(stack, false);
        }
    }

    public static void applyNamePrefix(ServerPlayerEntity p, String lifepath) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        Scoreboard sb = server.getScoreboard();
        String playerName = p.getNameForScoreboard();

        Team current = sb.getScoreHolderTeam(playerName);
        if (current != null && current.getName().startsWith("nc_lp_")) {
            sb.removeScoreHolderFromTeam(playerName, current);
        }

        if (lifepath == null || lifepath.isEmpty()) return;

        String teamName = "nc_lp_" + lifepath;
        Team team = sb.getTeam(teamName);
        if (team == null) {
            team = sb.addTeam(teamName);
        }

        Formatting color = switch (lifepath) {
            case "nomad" -> Formatting.GOLD;
            case "streetkid" -> Formatting.YELLOW;
            case "corpo" -> Formatting.AQUA;
            default -> Formatting.WHITE;
        };

        team.setPrefix(Text.literal("[").append(Text.translatable("lifepath.sandevistan." + lifepath + ".tag")).append("] ").formatted(color));
        team.setColor(Formatting.WHITE);
        sb.addScoreHolderToTeam(playerName, team);
    }

    public static double getContractRewardMult(ServerPlayerEntity p) {
        if (p.getServer() == null) return 1.0;
        CyberwareStorage st = CyberwareStorage.get(p.getServer());
        double mult = "streetkid".equals(st.getLifepath(p.getUuid())) ? 1.20 : 1.0;
        if (st.hasTrait(p.getUuid(), "lucky")) mult += 0.15;
        if (st.hasTrait(p.getUuid(), "unlucky")) mult -= 0.15;
        return Math.max(0.25, mult);
    }

    public static double getDropPointSellMult(ServerPlayerEntity p) {
        if (p.getServer() == null) return 1.0;
        CyberwareStorage st = CyberwareStorage.get(p.getServer());
        double mult = "streetkid".equals(st.getLifepath(p.getUuid())) ? 1.10 : 1.0;
        if (st.hasTrait(p.getUuid(), "scavenger_pro")) mult += 0.15;
        return mult;
    }

    public static double getXpMult(ServerPlayerEntity p) {
        if (p.getServer() == null) return 1.0;
        CyberwareStorage st = CyberwareStorage.get(p.getServer());
        double mult = "nomad".equals(st.getLifepath(p.getUuid())) ? 1.25 : 1.0;
        if (st.hasTrait(p.getUuid(), "self_taught")) mult += 0.20;
        if (st.hasTrait(p.getUuid(), "slow_learner")) mult -= 0.15;
        return Math.max(0.25, mult);
    }

    public static long getShopPrice(ServerPlayerEntity p, long basePrice) {
        if (p.getServer() == null) return basePrice;
        CyberwareStorage st = CyberwareStorage.get(p.getServer());
        double mult = "corpo".equals(st.getLifepath(p.getUuid())) ? 0.85 : 1.0;
        if (st.hasTrait(p.getUuid(), "debtor")) mult += 0.10;
        return Math.max(1L, Math.round(basePrice * mult));
    }

    public static float getWeaponSpreadMult(ServerPlayerEntity p, boolean aiming) {
        if (p.getServer() == null) return 1.0f;
        CyberwareStorage st = CyberwareStorage.get(p.getServer());
        float mult = 1.0f;
        if (st.hasTrait(p.getUuid(), "cold_blooded")) mult *= 0.75f;
        if (!aiming && st.hasTrait(p.getUuid(), "clumsy_shooter")) mult *= 1.35f;
        return mult;
    }

    public static float getWeaponReloadMult(ServerPlayerEntity p) {
        if (p.getServer() == null) return 1.0f;
        CyberwareStorage st = CyberwareStorage.get(p.getServer());
        float mult = 1.0f;
        if (st.hasTrait(p.getUuid(), "cold_blooded")) mult *= 0.85f;
        if (st.hasTrait(p.getUuid(), "clumsy_shooter")) mult *= 1.15f;
        return mult;
    }

    public static int getPsychosisThreshold(ServerPlayerEntity p) {
        if (p.getServer() == null) return 4;
        CyberwareStorage st = CyberwareStorage.get(p.getServer());
        if (st.hasTrait(p.getUuid(), "weak_nerves")) return 3;
        if (st.hasTrait(p.getUuid(), "iron_nerves")) return 5;
        return 4;
    }
}
