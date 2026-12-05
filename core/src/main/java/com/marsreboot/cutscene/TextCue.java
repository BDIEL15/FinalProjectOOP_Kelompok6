package com.marsreboot.cutscene;

/** Text drawn over the scene: a place caption, an alert, terminal output or the game title. */
public record TextCue(float start, float end, Style style, String text, float cps, float y) implements CutsceneCue {
    public enum Style { CAPTION, ALERT, TERMINAL, TITLE }

    private static final float FADE = 0.4f;

    @Override
    public void apply(CutsceneFrame frame, float time) {
        if (time > end) return;
        int visible = cps <= 0f ? text.length() : Math.min(text.length(), (int) ((time - start) * cps));
        frame.texts.add(new CutsceneFrame.Text(style, text, visible, y, Math.min(1f, (time - start) / FADE)));
    }
}
