package com.marsreboot.cutscene;

/** Typed dialogue or narration; {@code cps} is characters per second. */
public record SubtitleCue(float start, float end, String speaker, String text, float cps) implements CutsceneCue {
    @Override
    public void apply(CutsceneFrame frame, float time) {
        if (time > end) return;
        int visible = start <= frame.revealedAt ? text.length()
            : Math.min(text.length(), (int) ((time - start) * cps));
        frame.subtitle = new CutsceneFrame.Subtitle(speaker, text, visible);
    }
}
