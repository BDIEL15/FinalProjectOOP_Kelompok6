package com.marsreboot.cutscene;

import com.badlogic.gdx.math.Interpolation;

/** Screen effects (shake, flash, fade) and particle emitters whose strength changes over time. */
public record EffectCue(float start, float end, Kind kind, float from, float to,
                        float x, float y, float toX, float toY, float depth,
                        Interpolation ease) implements CutsceneCue {
    public enum Kind { SHAKE, FLASH, FADE, DUST, EXHAUST }

    @Override
    public void apply(CutsceneFrame frame, float time) {
        float t = progress(time);
        float strength = CutsceneFrame.lerp(from, to, t);
        if (kind == Kind.FADE) {
            frame.fade = strength; // keeps its final value, so a fade-out stays dark until the cut
            return;
        }
        if (time > end) return;
        switch (kind) {
            case SHAKE -> frame.shake = frame.reducedMotion ? 0f : strength;
            case FLASH -> frame.flash = frame.reducedMotion ? 0f : strength;
            default -> {
                float moved = ease.apply(t); // same easing as sprites, so exhaust stays under its rocket
                frame.emitters.add(new CutsceneFrame.Emitter(kind, strength,
                    CutsceneFrame.lerp(x, toX, moved), CutsceneFrame.lerp(y, toY, moved), depth, time - start));
            }
        }
    }
}
