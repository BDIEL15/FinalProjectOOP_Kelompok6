package com.marsreboot.habitat;

/**
 * Size of the code editor's font, as a percentage of the original size. Players on a large or full
 * screen see the whole UI scaled up, so they can shrink the code text (or enlarge it) without
 * touching the rest of the UI. Pure logic; {@link HabitatUi} applies it.
 */
final class CodeFontSize {
    static final int MIN = 50;
    static final int MAX = 160;
    static final int STEP = 10;
    static final int DEFAULT = 100;
    /** Scale of the mono BMFont (editor, line numbers) at 100%. */
    static final float BASE_SCALE = 0.53f;
    /** Scale of the sans BMFonts of the Mission and Output windows at 100%. */
    static final float UI_BASE_SCALE = 0.50f;
    /** No key of the font shortcuts. */
    static final int NONE = Integer.MIN_VALUE;
    /** Minimum time between two wheel steps, so a touchpad pinch does not jump to the limit. */
    static final long WHEEL_INTERVAL_NANOS = 120_000_000L;
    private static final float BASE_GUTTER = 26f;

    private CodeFontSize() {}

    /** Nearest allowed size: a multiple of {@link #STEP} between {@link #MIN} and {@link #MAX}. */
    static int clamp(int percent) {
        int stepped = Math.round(percent / (float) STEP) * STEP;
        return Math.max(MIN, Math.min(MAX, stepped));
    }

    /** One step larger ({@code direction > 0}), smaller ({@code < 0}), or back to the default (0). */
    static int step(int percent, int direction) {
        if (direction == 0) return DEFAULT;
        return clamp(clamp(percent) + (direction > 0 ? STEP : -STEP));
    }

    static float scale(int percent) {
        return BASE_SCALE * clamp(percent) / 100f;
    }

    static float uiScale(int percent) {
        return UI_BASE_SCALE * clamp(percent) / 100f;
    }

    /** Ctrl + this key: larger (+1), smaller (-1) or reset (0); {@link #NONE} for any other key. */
    static int keyDirection(int keycode) {
        return switch (keycode) {
            case com.badlogic.gdx.Input.Keys.EQUALS, com.badlogic.gdx.Input.Keys.PLUS,
                 com.badlogic.gdx.Input.Keys.NUMPAD_ADD -> 1;
            case com.badlogic.gdx.Input.Keys.MINUS, com.badlogic.gdx.Input.Keys.NUMPAD_SUBTRACT -> -1;
            case com.badlogic.gdx.Input.Keys.NUM_0, com.badlogic.gdx.Input.Keys.NUMPAD_0 -> 0;
            default -> NONE;
        };
    }

    /** Wheel up (negative scroll) makes the font larger, like in an IDE. */
    static int wheelDirection(float amountY) {
        return amountY < 0f ? 1 : -1;
    }

    /** Width of the line-number column, so three-digit numbers still fit when the font is large. */
    static float gutterWidth(int percent) {
        return Math.max(14f, BASE_GUTTER * clamp(percent) / 100f);
    }

    static String label(int percent) {
        return clamp(percent) + "%";
    }
}
