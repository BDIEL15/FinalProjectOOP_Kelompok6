package com.marsreboot;

/**
 * Timing of the title screen, without OpenGL: fade in, camera descent, outpost lights, logo reveal,
 * typed story, menu, and the fade out when leaving. All values derive from elapsed time, so the
 * same time always gives the same frame.
 */
public final class TitleSequence {
    public enum Phase { INTRO, LOGO, STORY, MENU }

    public static final String[] STORY = {
        "Badai debu memutus komunikasi. Habitat Anda rusak dan kebunnya layu.",
        "Satu hal masih menyala: rover pendamping, yang menurut perintah Python.",
        "Tulis kode. Pulihkan makanan, air, lalu pompa utama."
    };

    static final float FADE_IN = 1.1f;
    static final float PAN_END = 3.0f;
    static final float LIGHTS_START = 1.9f;
    static final float LIGHTS_END = 3.1f;
    static final float LOGO_START = 2.5f;
    static final float LOGO_REVEAL = 0.9f;
    static final float LOGO_GLOW = LOGO_START + LOGO_REVEAL;
    static final float STORY_START = 4.1f;
    static final float CHARS_PER_SECOND = 42f;
    static final float LINE_PAUSE = 0.45f;
    static final float MENU_DELAY = 0.35f;
    static final float MENU_IN = 0.55f;
    static final float RETURN_FADE = 0.45f;
    static final float LEAVE = 0.45f;
    /** Lamps stutter on/off before they hold; pairs of [on, off] times relative to LIGHTS_START. */
    private static final float[] FLICKER = {0.00f, 0.08f, 0.22f, 0.27f, 0.42f, 0.62f, 0.70f, 0.74f};

    private final boolean returning;
    private final boolean reducedMotion;
    private final float storyEnd;
    private final float menuStart;
    private float time;
    private float leaveTime = -1f;

    public TitleSequence(boolean returning, boolean reducedMotion) {
        this.returning = returning;
        this.reducedMotion = reducedMotion;
        float end = STORY_START;
        for (int i = 0; i < STORY.length; i++) {
            end += STORY[i].length() / CHARS_PER_SECOND;
            if (i < STORY.length - 1) end += LINE_PAUSE;
        }
        storyEnd = end;
        menuStart = storyEnd + MENU_DELAY;
        // Coming back from the game skips the intro: straight to the menu, with a short fade.
        time = returning ? menuStart : 0f;
    }

    public void update(float delta) {
        float dt = Math.max(0f, Math.min(delta, 0.1f));
        time += dt;
        if (leaveTime >= 0f) leaveTime += dt;
    }

    /** Enter/click before the menu: jump to the end of the intro with everything revealed. */
    public void skipToMenu() {
        if (time < menuStart) time = menuStart;
    }

    public void leave() {
        if (leaveTime < 0f) leaveTime = 0f;
    }

    public boolean isLeaving() { return leaveTime >= 0f; }

    public boolean isLeaveDone() { return leaveTime >= LEAVE; }

    public float time() { return time; }

    public boolean returning() { return returning; }

    public Phase phase() {
        if (time >= menuStart) return Phase.MENU;
        if (time >= STORY_START) return Phase.STORY;
        if (time >= LOGO_START) return Phase.LOGO;
        return Phase.INTRO;
    }

    public boolean menuReady() { return time >= menuStart; }

    /** Opacity of the black cover: fades in at the start (or on return) and out when leaving. */
    public float blackAlpha() {
        float in;
        if (returning) in = 1f - clamp((time - menuStart) / RETURN_FADE);
        else in = 1f - clamp(time / FADE_IN);
        float out = leaveTime < 0f ? 0f : clamp(leaveTime / LEAVE);
        return Math.max(in, out);
    }

    /** 0 = camera high in the sky, 1 = resting on the horizon. Eased out. */
    public float cameraRest() {
        if (reducedMotion || returning) return 1f;
        float t = clamp(time / PAN_END);
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    /** Outpost lights: stutter on, then hold. */
    public float lights() {
        if (reducedMotion || returning) return time >= (returning ? 0f : LIGHTS_START) ? 1f : 0f;
        float t = time - LIGHTS_START;
        if (t < 0f) return 0f;
        float total = LIGHTS_END - LIGHTS_START;
        if (t >= total) return 1f;
        float k = t / total;
        for (int i = 0; i < FLICKER.length; i += 2) {
            if (k >= FLICKER[i] && k < FLICKER[i + 1]) return 0.85f;
        }
        return k > FLICKER[FLICKER.length - 1] ? clamp((k - 0.74f) / 0.26f) : 0.08f;
    }

    /** Fraction of the logo uncovered from left to right. */
    public float logoReveal() {
        if (reducedMotion) return time >= LOGO_START ? 1f : 0f;
        return clamp((time - LOGO_START) / LOGO_REVEAL);
    }

    /** Short flare when the logo finishes: 0 before, peaks at 1 just after, settles back to 0. */
    public float logoFlare() {
        if (reducedMotion || returning) return 0f;
        float t = time - LOGO_GLOW;
        if (t < 0f) return 0f;
        if (t < 0.08f) return t / 0.08f;
        return Math.max(0f, 1f - (t - 0.08f) / 0.6f);
    }

    /** Characters of story line {@code line} that are typed so far; the whole line once the menu shows. */
    public int typedChars(int line) {
        if (returning) return 0;
        if (time >= menuStart) return STORY[line].length();
        float start = STORY_START;
        for (int i = 0; i < line; i++) start += STORY[i].length() / CHARS_PER_SECOND + LINE_PAUSE;
        int typed = (int) ((time - start) * CHARS_PER_SECOND);
        return Math.max(0, Math.min(STORY[line].length(), typed));
    }

    /** Line that currently shows the typing cursor, or -1 when no line is being typed. */
    public int cursorLine() {
        if (returning || time >= storyEnd) return -1;
        for (int i = STORY.length - 1; i >= 0; i--) {
            if (typedChars(i) > 0) return i;
        }
        return time >= STORY_START ? 0 : -1;
    }

    /** Menu entrance, 0..1 eased (slide up and fade in). */
    public float menuIn() {
        if (returning) return 1f;
        float t = clamp((time - menuStart) / MENU_IN);
        if (reducedMotion) return t > 0f ? 1f : 0f;
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    private static float clamp(float v) {
        return v < 0f ? 0f : Math.min(1f, v);
    }
}
