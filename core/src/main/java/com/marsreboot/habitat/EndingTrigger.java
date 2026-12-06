package com.marsreboot.habitat;

/**
 * Decides when the ending cutscene starts: once every puzzle is done and the habitat has been quiet
 * (no Run, replay or dialogue) for {@link #QUIET_SECONDS}. The quiet wait lets the last puzzle's
 * closing dialogue, which starts 1.5 s after success, play first. Fires at most once.
 */
final class EndingTrigger {
    static final float QUIET_SECONDS = 2f;
    /** A long frame (window drag, pause) must not count as a long quiet moment. */
    private static final float MAX_STEP = 0.1f;

    private float quiet;
    private boolean fired;

    /** Returns true on the one frame the ending should start. */
    boolean update(float delta, boolean allComplete, boolean busy) {
        if (fired) return false;
        if (!allComplete || busy) {
            quiet = 0f;
            return false;
        }
        quiet += Math.min(delta, MAX_STEP);
        if (quiet < QUIET_SECONDS) return false;
        fired = true;
        return true;
    }
}
