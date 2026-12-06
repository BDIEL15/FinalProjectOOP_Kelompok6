package com.marsreboot.habitat;

/** Code font size steps, limits and scale; no OpenGL. */
public final class CodeFontTest {
    private static int count;

    public static void main(String[] args) {
        check(CodeFontSize.DEFAULT == 100 && CodeFontSize.scale(100) == CodeFontSize.BASE_SCALE,
            "100% is the original size, so existing players see no change");
        check(CodeFontSize.scale(50) < CodeFontSize.scale(100) && CodeFontSize.scale(160) > CodeFontSize.scale(100),
            "smaller percent gives a smaller font");
        check(Math.abs(CodeFontSize.scale(160) - 1.6f * CodeFontSize.BASE_SCALE) < 1e-6f, "160% is 1.6 times the size");
        check(Math.abs(CodeFontSize.uiScale(50) - 0.25f) < 1e-6f && CodeFontSize.uiScale(100) == CodeFontSize.UI_BASE_SCALE,
            "the sans fonts of the Mission and Output windows scale the same way");

        check(CodeFontSize.step(100, 1) == 110 && CodeFontSize.step(100, -1) == 90, "one step is 10%");
        check(CodeFontSize.step(50, -1) == 50, "cannot go below the minimum");
        check(CodeFontSize.step(160, 1) == 160, "cannot go above the maximum");
        check(CodeFontSize.step(140, 0) == 100, "zero direction resets to the default");

        int p = CodeFontSize.DEFAULT;
        int presses = 0;
        while (p > CodeFontSize.MIN) {
            p = CodeFontSize.step(p, -1);
            presses++;
        }
        check(presses == 5, "five presses reach the smallest size, was " + presses);

        check(CodeFontSize.clamp(97) == 100 && CodeFontSize.clamp(104) == 100 && CodeFontSize.clamp(106) == 110,
            "stored values snap to the nearest step");
        check(CodeFontSize.clamp(-5) == 50 && CodeFontSize.clamp(9999) == 160, "damaged settings fall back into range");
        check(CodeFontSize.step(97, 1) == 110, "a damaged stored value still steps cleanly");

        check(CodeFontSize.gutterWidth(100) == 26f, "gutter keeps its original width at 100%");
        check(CodeFontSize.gutterWidth(160) > CodeFontSize.gutterWidth(100), "gutter widens with the font");

        var keys = com.badlogic.gdx.Input.Keys.class;
        check(CodeFontSize.keyDirection(com.badlogic.gdx.Input.Keys.EQUALS) == 1 && CodeFontSize.keyDirection(com.badlogic.gdx.Input.Keys.PLUS) == 1
            && CodeFontSize.keyDirection(com.badlogic.gdx.Input.Keys.NUMPAD_ADD) == 1, "Ctrl + / = / numpad + enlarge");
        check(CodeFontSize.keyDirection(com.badlogic.gdx.Input.Keys.MINUS) == -1 && CodeFontSize.keyDirection(com.badlogic.gdx.Input.Keys.NUMPAD_SUBTRACT) == -1,
            "Ctrl - / numpad - shrink");
        check(CodeFontSize.keyDirection(com.badlogic.gdx.Input.Keys.NUM_0) == 0 && CodeFontSize.keyDirection(com.badlogic.gdx.Input.Keys.NUMPAD_0) == 0, "Ctrl 0 resets");
        check(CodeFontSize.keyDirection(com.badlogic.gdx.Input.Keys.A) == CodeFontSize.NONE
            && CodeFontSize.keyDirection(com.badlogic.gdx.Input.Keys.ENTER) == CodeFontSize.NONE, "other keys are left to the editor");
        check(CodeFontSize.wheelDirection(-1f) == 1 && CodeFontSize.wheelDirection(1f) == -1, "wheel up enlarges, wheel down shrinks");
        check(CodeFontSize.gutterWidth(50) >= 14f, "gutter never collapses");
        check(CodeFontSize.label(100).equals("100%") && CodeFontSize.label(7).equals("50%"), "label shows the clamped percent");

        System.out.println("PASS: " + count + " code font size checks.");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        count++;
    }
}
