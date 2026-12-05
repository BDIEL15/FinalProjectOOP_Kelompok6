package com.marsreboot.cutscene;

/** Shows one facial expression beside the subtitle. */
public record PortraitCue(float start, float end, String sprite, int expression) implements CutsceneCue {
    private static final float FADE = 0.25f;

    @Override
    public void apply(CutsceneFrame frame, float time) {
        if (time > end) return;
        float alpha = Math.min(1f, (time - start) / FADE);
        frame.portrait = new CutsceneFrame.Portrait(sprite, expression, alpha, time - start);
    }
}
