package ru.sandevistan.client;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import ru.sandevistan.SandevistanMod;

import java.util.List;
import java.util.Random;

public final class CyberRadioManager {
    public record AudioClip(String id, SoundEvent sound, boolean isAd) {}

    public static final List<AudioClip> MUSIC_PLAYLIST = List.of(
        new AudioClip("track_1", SandevistanMod.RADIO_TRACK_1, false),
        new AudioClip("track_2", SandevistanMod.RADIO_TRACK_2, false),
        new AudioClip("track_3", SandevistanMod.RADIO_TRACK_3, false),
        new AudioClip("track_4", SandevistanMod.RADIO_TRACK_4, false),
        new AudioClip("track_5", SandevistanMod.RADIO_TRACK_5, false),
        new AudioClip("track_6", SandevistanMod.RADIO_TRACK_6, false),
        new AudioClip("track_7", SandevistanMod.RADIO_TRACK_7, false),
        new AudioClip("track_8", SandevistanMod.RADIO_TRACK_8, false),
        new AudioClip("track_9", SandevistanMod.RADIO_TRACK_9, false),
        new AudioClip("track_10", SandevistanMod.RADIO_TRACK_10, false),
        new AudioClip("track_11", SandevistanMod.RADIO_TRACK_11, false),
        new AudioClip("track_12", SandevistanMod.RADIO_TRACK_12, false),
        new AudioClip("track_13", SandevistanMod.RADIO_TRACK_13, false),
        new AudioClip("track_14", SandevistanMod.RADIO_TRACK_14, false),
        new AudioClip("track_15", SandevistanMod.RADIO_TRACK_15, false),
        new AudioClip("track_16", SandevistanMod.RADIO_TRACK_16, false),
        new AudioClip("track_17", SandevistanMod.RADIO_TRACK_17, false),
        new AudioClip("track_18", SandevistanMod.RADIO_TRACK_18, false),
        new AudioClip("track_19", SandevistanMod.RADIO_TRACK_19, false),
        new AudioClip("track_20", SandevistanMod.RADIO_TRACK_20, false)
    );

    public static final List<AudioClip> AD_BREAKS = List.of(
        new AudioClip("ad_1", SandevistanMod.RADIO_AD_1, true),
        new AudioClip("ad_2", SandevistanMod.RADIO_AD_2, true),
        new AudioClip("ad_3", SandevistanMod.RADIO_AD_3, true),
        new AudioClip("ad_4", SandevistanMod.RADIO_AD_4, true),
        new AudioClip("ad_5", SandevistanMod.RADIO_AD_5, true),
        new AudioClip("ad_6", SandevistanMod.RADIO_AD_6, true),
        new AudioClip("ad_7", SandevistanMod.RADIO_AD_7, true),
        new AudioClip("ad_8", SandevistanMod.RADIO_AD_8, true)
    );

    private static final Random RNG = new Random();
    private static int trackIndex = 0;
    private static AudioClip currentClip = MUSIC_PLAYLIST.get(0);
    private static boolean playing = false;
    private static boolean lastWasAd = false;
    private static float volume = 0.8f;
    private static long clipStartMs = 0L;
    private static SoundInstance currentInstance = null;

    public static boolean isPlaying() {
        return playing;
    }

    public static float getVolume() {
        return volume;
    }

    public static AudioClip getCurrentClip() {
        return currentClip;
    }
    public static void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("radio")
            .then(ClientCommandManager.literal("skip")
                .executes(ctx -> {
                    lastWasAd = false;
                    trackIndex = (trackIndex + 1) % MUSIC_PLAYLIST.size();
                    AudioClip next = MUSIC_PLAYLIST.get(trackIndex);
                    playClip(next);
                    ctx.getSource().sendFeedback(Text.literal("§b[NIGHT CITY RADIO]: §eВключён трек: §f" + Text.translatable("radio.sandevistan." + next.id()).getString()));
                    return 1;
                }))
            .then(ClientCommandManager.literal("ad")
                .executes(ctx -> {
                    if (AD_BREAKS.isEmpty()) return 0;
                    lastWasAd = true;
                    AudioClip ad = AD_BREAKS.get(RNG.nextInt(AD_BREAKS.size()));
                    playClip(ad);
                    ctx.getSource().sendFeedback(Text.literal("§b[NIGHT CITY RADIO]: §cЗапущена реклама (§f" + ad.id() + "§c)"));
                    return 1;
                }))
        );
    }

    public static void toggleRadio() {
        if (playing) {
            stop();
        } else {
            lastWasAd = false;
            trackIndex = RNG.nextInt(MUSIC_PLAYLIST.size());
            playClip(MUSIC_PLAYLIST.get(trackIndex));
        }
    }

    public static void changeVolume(float delta) {
        volume = Math.max(0.1f, Math.min(1.0f, Math.round((volume + delta) * 10f) / 10f));
        if (playing && currentClip != null) {
            playClip(currentClip);
        }
    }

    private static void playClip(AudioClip clip) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        stopInternal(client);

        currentClip = clip;
        client.getMusicTracker().stop();
        currentInstance = new PositionedSoundInstance(
            clip.sound().getId(),
            SoundCategory.RECORDS,
            volume,
            1.0f,
            SoundInstance.createRandom(),
            false,
            0,
            SoundInstance.AttenuationType.NONE,
            0.0,
            0.0,
            0.0,
            true
        );
        client.getSoundManager().play(currentInstance);
        playing = true;
        clipStartMs = System.currentTimeMillis();
    }

    public static void stop() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            stopInternal(client);
        }
        playing = false;
        clipStartMs = 0L;
    }

    private static void stopInternal(MinecraftClient client) {
        if (currentInstance != null) {
            client.getSoundManager().stop(currentInstance);
            currentInstance = null;
        }
    }

    public static void tick(MinecraftClient client) {
        if (!playing || client.world == null || currentClip == null) return;
        client.getMusicTracker().stop();

        long elapsed = System.currentTimeMillis() - clipStartMs;
        if (elapsed > 2000L && (currentInstance == null || !client.getSoundManager().isPlaying(currentInstance))) {
            if (!lastWasAd && !AD_BREAKS.isEmpty() && RNG.nextInt(100) < 25) {
                lastWasAd = true;
                AudioClip ad = AD_BREAKS.get(RNG.nextInt(AD_BREAKS.size()));
                playClip(ad);
            } else {
                lastWasAd = false;
                trackIndex = (trackIndex + 1) % MUSIC_PLAYLIST.size();
                playClip(MUSIC_PLAYLIST.get(trackIndex));
            }
        }
    }
}
