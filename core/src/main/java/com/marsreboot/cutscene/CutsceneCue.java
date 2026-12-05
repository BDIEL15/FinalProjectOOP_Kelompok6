package com.marsreboot.cutscene;

/**
 * One timed element of a shot. Times are seconds from the start of the shot.
 * Each kind of cue decides what it contributes, so playback never checks cue types.
 */
public interface CutsceneCue {
    float start();

    float end();

    /** Adds this cue's state at {@code time} to the frame. Must depend only on its arguments. */
    default void apply(CutsceneFrame frame, float time) {}

    /** Runs once when playback reaches {@link #start()}; {@code skipped} when the player jumped over it. */
    default void trigger(CutsceneAudioOutput audio, boolean skipped) {}

    /** Progress from 0 to 1 between start and end. */
    default float progress(float time) {
        float length = end() - start();
        return length <= 0f ? 1f : Math.max(0f, Math.min(1f, (time - start()) / length));
    }
}
