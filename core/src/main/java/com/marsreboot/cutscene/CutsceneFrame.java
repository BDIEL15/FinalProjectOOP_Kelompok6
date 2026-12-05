package com.marsreboot.cutscene;

import java.util.ArrayList;
import java.util.List;

/** Everything needed to draw one moment of the cutscene. Rebuilt for each sample; holds no GL resources. */
public final class CutsceneFrame {
    /** A sprite in 960x600 layout units around the screen centre; depth 1 is the focus plane, larger is farther. */
    public static final class SpriteState {
        public String sprite;
        public int frame;
        public float x, y, width, height, depth, rotation, alpha;
        public boolean flipX;
        /** RGBA8888. */
        public int tint;
    }

    /** Particles, computed from time alone by the stage. */
    public record Emitter(EffectCue.Kind kind, float strength, float x, float y, float depth, float time) {}

    public record Subtitle(String speaker, String text, int visibleChars) {}

    public record Text(TextCue.Style style, String text, int visibleChars, float y, float alpha) {}

    public record Portrait(String sprite, int expression, float alpha, float time) {}

    public final boolean reducedMotion;
    /** Subtitles that started at or before this shot time are shown in full. */
    final float revealedAt;
    public final float time;
    public final List<SpriteState> sprites = new ArrayList<>();
    public final List<Emitter> emitters = new ArrayList<>();
    public final List<Text> texts = new ArrayList<>();
    public float cameraX, cameraY, cameraZ;
    public float shake, flash, fade;
    public Subtitle subtitle;
    public Portrait portrait;

    CutsceneFrame(boolean reducedMotion, float revealedAt, float time) {
        this.reducedMotion = reducedMotion;
        this.revealedAt = revealedAt;
        this.time = time;
    }

    static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }
}
