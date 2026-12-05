package com.marsreboot.cutscene;

/** Switches the music or plays a sound once. Music still changes when its shot is skipped; sounds do not play. */
public record AudioCue(float start, boolean isMusic, String id) implements CutsceneCue {
    @Override
    public float end() {
        return start;
    }

    @Override
    public void trigger(CutsceneAudioOutput audio, boolean skipped) {
        if (isMusic) audio.music(id);
        else if (!skipped) audio.sound(id);
    }
}
