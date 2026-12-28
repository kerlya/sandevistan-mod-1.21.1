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
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class LifepathManager {
    public record TraitDef(String id, int cost, boolean positive) {}

    public static final List<TraitDef> ALL_TRAITS = List.of(
        new TraitDef("cold_blooded", -3, true),
        new TraitDef("thick_skinned", -3, true),
        new TraitDef("self_taught", -2, true),
        new TraitDef("night_owl", -2, true),
        new TraitDef("athlete", -2, true),
        new TraitDef("weak_nerves", 3, false),
        new TraitDef("fragile", 3, false),
        new TraitDef("clumsy_shooter", 2, false),
        new TraitDef("debtor", 2, false),
        new TraitDef("slow_metabolism", 2, false)
    );

    public static int getBasePoints(String lifepath) {
        return switch (lifepath) {
            case "nomad" -> 2;
            case "streetkid" -> 0;
            case "corpo" -> -2;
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
                if (def != null && validTraits.add(def.id())) {
                    points += def.cost();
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
        p.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 1.0f, 1.1f);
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
        return "streetkid".equals(CyberwareStorage.get(p.getServer()).getLifepath(p.getUuid())) ? 1.20 : 1.0;
    }

    public static double getDropPointSellMult(ServerPlayerEntity p) {
        if (p.getServer() == null) return 1.0;
        return "streetkid".equals(CyberwareStorage.get(p.getServer()).getLifepath(p.getUuid())) ? 1.10 : 1.0;
    }

    public static double getXpMult(ServerPlayerEntity p) {
        if (p.getServer() == null) return 1.0;
        CyberwareStorage st = CyberwareStorage.get(p.getServer());
        double mult = "nomad".equals(st.getLifepath(p.getUuid())) ? 1.25 : 1.0;
        if (st.hasTrait(p.getUuid(), "self_taught")) mult += 0.20;
        return mult;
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
        return CyberwareStorage.get(p.getServer()).hasTrait(p.getUuid(), "weak_nerves") ? 3 : 4;
    }
}
