package com.marsreboot;

/** Dependency-free checks of the title screen timing (no OpenGL). */
public final class TitleSequenceTest {
    private static int count;

    public static void main(String[] args) {
        firstLaunchRunsIntroInOrder();
        storyTypesLineByLineThenMenu();
        skipJumpsToMenuWithEverythingShown();
        returningShowsMenuAtOnce();
        reducedMotionDropsMovement();
        leavingFadesOutOnce();
        System.out.println("PASS: " + count + " title sequence checks.");
    }

    private static void firstLaunchRunsIntroInOrder() {
        TitleSequence s = new TitleSequence(false, false);
        check(s.phase() == TitleSequence.Phase.INTRO, "starts in intro");
        check(s.blackAlpha() == 1f, "starts black");
        check(s.cameraRest() == 0f, "camera starts high");
        check(s.lights() == 0f, "outpost starts dark");
        check(s.logoReveal() == 0f, "logo hidden at start");
        check(!s.menuReady(), "no menu at start");
        advance(s, TitleSequence.LOGO_GLOW + 0.05f);
        check(s.blackAlpha() == 0f, "fade-in done");
        check(s.cameraRest() == 1f, "camera rests on the horizon");
        check(s.phase() == TitleSequence.Phase.LOGO, "logo phase after the descent");
        check(s.lights() == 1f, "outpost lit after the flicker");
        check(s.logoReveal() == 1f, "logo fully revealed");
        check(s.logoFlare() > 0f, "logo flares after the reveal");
    }

    private static void storyTypesLineByLineThenMenu() {
        TitleSequence s = new TitleSequence(false, false);
        advance(s, TitleSequence.STORY_START + 0.2f);
        check(s.phase() == TitleSequence.Phase.STORY, "story phase");
        int first = s.typedChars(0);
        check(first > 0 && first < TitleSequence.STORY[0].length(), "first line is being typed");
        check(s.typedChars(1) == 0, "second line waits");
        check(s.cursorLine() == 0, "cursor on the first line");
        int guard = 0;
        while (!s.menuReady() && guard++ < 10_000) s.update(1f / 60f);
        for (int i = 0; i < TitleSequence.STORY.length; i++) {
            check(s.typedChars(i) == TitleSequence.STORY[i].length(), "line " + i + " fully typed before the menu");
        }
        check(s.cursorLine() == -1, "no cursor once the story is done");
        check(s.phase() == TitleSequence.Phase.MENU, "menu phase");
        check(s.menuIn() < 0.5f, "menu slides in");
        advance(s, 1f);
        check(s.menuIn() == 1f, "menu fully in");
    }

    private static void skipJumpsToMenuWithEverythingShown() {
        TitleSequence s = new TitleSequence(false, false);
        s.update(0.5f);
        s.skipToMenu();
        check(s.menuReady(), "skip shows the menu");
        check(s.logoReveal() == 1f && s.lights() == 1f && s.cameraRest() == 1f, "skip completes the intro");
        check(s.typedChars(2) == TitleSequence.STORY[2].length(), "skip finishes the story");
        float t = s.time();
        s.skipToMenu();
        check(s.time() == t, "skipping again changes nothing");
    }

    private static void returningShowsMenuAtOnce() {
        TitleSequence s = new TitleSequence(true, false);
        check(s.menuReady() && s.menuIn() == 1f, "menu ready at once");
        check(s.typedChars(0) == 0 && s.cursorLine() == -1, "story hidden when returning");
        check(s.cameraRest() == 1f && s.lights() == 1f && s.logoReveal() == 1f, "scene already set");
        check(s.blackAlpha() == 1f, "short fade from black");
        advance(s, TitleSequence.RETURN_FADE + 0.01f);
        check(s.blackAlpha() == 0f, "fade done");
    }

    private static void reducedMotionDropsMovement() {
        TitleSequence s = new TitleSequence(false, true);
        check(s.cameraRest() == 1f, "no camera descent");
        advance(s, TitleSequence.LOGO_START + 0.01f);
        check(s.logoReveal() == 1f, "logo appears without a wipe");
        check(s.logoFlare() == 0f, "no flare");
        check(s.lights() == 1f, "lights on without flicker");
    }

    private static void leavingFadesOutOnce() {
        TitleSequence s = new TitleSequence(true, false);
        advance(s, 1f);
        check(!s.isLeaving() && s.blackAlpha() == 0f, "idle on the menu");
        s.leave();
        advance(s, TitleSequence.LEAVE * 0.5f);
        check(s.blackAlpha() > 0.4f && s.blackAlpha() < 0.6f, "fading out");
        check(!s.isLeaveDone(), "not done halfway");
        s.leave();
        advance(s, TitleSequence.LEAVE * 0.6f);
        check(s.isLeaveDone() && s.blackAlpha() == 1f, "leave restarts nothing and ends black");
    }

    private static void advance(TitleSequence s, float seconds) {
        while (seconds > 0f) {
            float step = Math.min(0.05f, seconds);
            s.update(step);
            seconds -= step;
        }
    }

    private static void check(boolean ok, String message) {
        count++;
        if (!ok) throw new AssertionError(message);
    }
}
