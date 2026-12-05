package com.marsreboot.habitat;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Small SFX player. Pure presentation: never affects simulation. Fails silent when audio is
 * unavailable (headless, no device) so gameplay and tests are unaffected.
 */
public final class SoundBank {
    public enum Sfx {
        CLICK("sfx_click", 0.82f),
        PANEL_OPEN("sfx_panel_open", 0.85f),
        PANEL_CLOSE("sfx_panel_close", 0.80f),
        FOOTSTEP("sfx_footstep", 0.72f),
        ROVER_MOVE("sfx_rover_move", 0.78f),
        HARVEST("sfx_harvest", 0.95f),
        WATER("sfx_water", 0.95f),
        RUN("sfx_run", 0.90f),
        STOP("sfx_stop", 0.85f),
        EMOTE("sfx_emote", 0.88f),
        SUCCESS("sfx_success", 1.00f),
        FAIL("sfx_fail", 0.92f),
        BLIP("cutscene/sfx_blip", 0.25f);

        final String file;
        final float volume;

        Sfx(String file, float volume) {
            this.file = file;
            this.volume = volume;
        }
    }

    private static final Map<Sfx, Sound> SOUNDS = new EnumMap<>(Sfx.class);
    private static boolean loaded;
    private static boolean muted;

    private SoundBank() {}

    public static boolean isMuted() { return muted; }

    public static void setMuted(boolean value) { muted = value; }

    public static void play(Sfx sfx) {
        if (muted || sfx == null) return;
        load();
        Sound sound = SOUNDS.get(sfx);
        if (sound != null) sound.play(sfx.volume);
    }

    /** Plays with subtle pitch randomization (presentation-only) to avoid robotic repetition. */
    public static void playVaried(Sfx sfx, float pitchSpread) {
        if (muted || sfx == null) return;
        load();
        Sound sound = SOUNDS.get(sfx);
        if (sound != null) {
            float spread = Math.max(0f, Math.min(0.25f, pitchSpread));
            float pitch = spread > 0f
                ? 1f + (ThreadLocalRandom.current().nextFloat() * 2f - 1f) * spread
                : 1f;
            sound.play(sfx.volume, pitch, 0f);
        }
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        if (Gdx.audio == null || Gdx.files == null) return;
        for (Sfx sfx : Sfx.values()) {
            try {
                String path = "audio/" + sfx.file + ".wav";
                FileHandle handle = Gdx.files.internal(path);
                if (!handle.exists()) handle = Gdx.files.local("assets/" + path);
                if (handle.exists()) SOUNDS.put(sfx, Gdx.audio.newSound(handle));
            } catch (RuntimeException ignored) {
                // No audio device or bad file: stay silent.
            }
        }
    }

    public static void dispose() {
        for (Sound s : SOUNDS.values()) s.dispose();
        SOUNDS.clear();
        loaded = false;
    }
}
