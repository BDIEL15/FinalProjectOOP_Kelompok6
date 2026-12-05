package com.marsreboot.cutscene;

/**
 * Plays a script over time. Visual state is sampled from the current shot time, so it does not depend
 * on frame rate; audio cues are triggered exactly once. Contains no OpenGL code.
 */
public final class CutsceneTimeline {
    private static final int CHARS_PER_BLIP = 3;

    private final CutsceneScript script;
    private final CutsceneAudioOutput audio;
    private final Runnable onFinished;
    private int shotIndex;
    private float time;
    private float triggeredUntil = -1f;
    private float revealedAt = -1f;
    private boolean finished;

    public CutsceneTimeline(CutsceneScript script, CutsceneAudioOutput audio, Runnable onFinished) {
        this.script = script;
        this.audio = audio;
        this.onFinished = onFinished;
    }

    public int shotIndex() { return shotIndex; }

    public float shotTime() { return time; }

    public boolean isFinished() { return finished; }

    public void update(float delta) {
        float remaining = Math.max(0f, delta);
        while (!finished) {
            float left = shot().duration() - time;
            if (remaining < left) {
                int typedBefore = typedChars();
                time += remaining;
                triggerUntil(time, false);
                if (typedChars() / CHARS_PER_BLIP > typedBefore / CHARS_PER_BLIP) audio.blip();
                return;
            }
            remaining -= left;
            triggerUntil(shot().duration(), false);
            nextShot();
        }
    }

    /** Completes the text being typed, or moves on to the next shot. */
    public void advance() {
        if (finished) return;
        CutsceneFrame.Subtitle subtitle = sample(true).subtitle;
        if (subtitle != null && subtitle.visibleChars() < subtitle.text().length()) {
            revealedAt = time;
            return;
        }
        triggerUntil(shot().duration(), true);
        audio.stopSounds();
        nextShot();
    }

    public void skipAll() {
        finish();
    }

    /** Builds the picture for the current moment. */
    public CutsceneFrame sample(boolean reducedMotion) {
        CutsceneFrame frame = new CutsceneFrame(reducedMotion, revealedAt, time);
        for (CutsceneCue cue : shot().cues()) {
            if (time >= cue.start()) cue.apply(frame, time);
        }
        return frame;
    }

    private CutsceneScript.Shot shot() {
        return script.shots().get(shotIndex);
    }

    private int typedChars() {
        CutsceneFrame.Subtitle subtitle = sample(true).subtitle;
        return subtitle == null ? 0 : subtitle.visibleChars();
    }

    private void triggerUntil(float until, boolean skipped) {
        for (CutsceneCue cue : shot().cues()) {
            if (cue.start() > triggeredUntil && cue.start() <= until) cue.trigger(audio, skipped);
        }
        triggeredUntil = Math.max(triggeredUntil, until);
    }

    private void nextShot() {
        if (shotIndex + 1 >= script.shots().size()) {
            finish();
            return;
        }
        shotIndex++;
        time = 0f;
        triggeredUntil = -1f;
        revealedAt = -1f;
    }

    private void finish() {
        if (finished) return;
        finished = true;
        onFinished.run();
    }
}
