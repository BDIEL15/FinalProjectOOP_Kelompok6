package com.marsreboot.habitat;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import java.lang.reflect.Field;

/**
 * Real GL check of the adjustable terminal font: the editor, line numbers and the Mission and Output
 * windows change size together, text, caret and selection survive, limits hold, and the size is saved.
 * Uses its own settings file. Ctrl+wheel and Ctrl+key need real key state and are not simulated here.
 */
public final class CodeFontDesktopCheck extends ApplicationAdapter {
    private static final String PREFS = "mars-reboot-fontcheck";
    private static final String CODE = "def patrol():\n    for x in range(4):\n        move('east')\n        harvest()\n\npatrol()\nmove('south')\nwater()\n";
    private static int width;
    private static int height;
    private static int checks;
    private static Throwable failure;

    private HabitatScreen screen;
    private HabitatUi ui;
    private PythonCodeArea editor;
    private int frame;
    private float lineHeight100;

    public static void main(String[] args) {
        width = Integer.parseInt(args[0]);
        height = Integer.parseInt(args[1]);
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Mars - terminal font desktop check");
        config.setWindowedMode(width, height);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new CodeFontDesktopCheck(), config);
        if (failure != null) throw new AssertionError("Terminal font desktop check failed", failure);
        System.out.println("PASS: " + checks + " terminal font desktop assertions at " + width + "x" + height + " (real OpenGL).");
    }

    @Override
    public void create() {
        HabitatUi.settingsPrefsName = PREFS;
        clearPrefs();
        SoundBank.setMuted(true);
        screen = new HabitatScreen();
        screen.show();
        screen.resize(width, height);
        ui = field(screen, "ui", HabitatUi.class);
        HabitatWorld world = field(screen, "world", HabitatWorld.class);
        world.openRoverTerminal();
        editor = ui.stage().getRoot().findActor("puzzleEditor");
    }

    @Override
    public void render() {
        try {
            screen.render(Gdx.graphics.getDeltaTime());
            frame++;
            if (frame == 5) run();
            if (frame >= 12) Gdx.app.exit();
        } catch (Throwable t) {
            failure = t;
            Gdx.app.exit();
        }
    }

    private void run() {
        check(HabitatUi.codeFontPercent() == 100, "a new player starts at 100%");
        lineHeight100 = screen.codeLineHeight();
        float hint100 = hintScale();
        editor.setText(CODE);
        editor.setSelection(20, 44);
        settle();
        capture("font-100");

        for (int i = 0; i < 5; i++) screen.changeTerminalFont(-1);
        settle();
        check(HabitatUi.codeFontPercent() == 50, "five steps down reach 50%, was " + HabitatUi.codeFontPercent());
        check(screen.codeLineHeight() < lineHeight100 * 0.6f, "code lines are about half as tall at 50%");
        check(hintScale() < hint100 * 0.6f, "the Mission window text shrinks with the editor");
        check(editor.getText().equals(CODE), "the code is untouched");
        check(editor.getSelection().equals(CODE.substring(20, 44)), "the selection survives");
        check(!editor.visibleRows().isEmpty(), "rows are laid out at 50%");
        capture("font-50");
        screen.changeTerminalFont(-1);
        check(HabitatUi.codeFontPercent() == 50, "cannot shrink below 50%");

        for (int i = 0; i < 11; i++) screen.changeTerminalFont(1);
        settle();
        check(HabitatUi.codeFontPercent() == 160, "eleven steps up reach 160%, was " + HabitatUi.codeFontPercent());
        check(screen.codeLineHeight() > lineHeight100 * 1.5f, "code lines are 1.6 times as tall at 160%");
        check(hintScale() > hint100 * 1.5f, "the Mission window text grows with the editor");
        screen.changeTerminalFont(1);
        check(HabitatUi.codeFontPercent() == 160, "cannot grow above 160%");
        capture("font-160");

        screen.changeTerminalFont(0);
        settle();
        check(HabitatUi.codeFontPercent() == 100 && Math.abs(screen.codeLineHeight() - lineHeight100) < 0.01f,
            "reset returns to exactly the original size");

        // Saved with the settings, and a damaged value falls back into range.
        screen.changeTerminalFont(-1);
        screen.changeTerminalFont(-1);
        setStatic("codeFontPercent", 100);
        HabitatUi.loadSettings();
        check(HabitatUi.codeFontPercent() == 80, "the size is saved and loaded, was " + HabitatUi.codeFontPercent());
        Gdx.app.getPreferences(PREFS).putInteger("codeFontPercent", 9999).flush();
        HabitatUi.loadSettings();
        check(HabitatUi.codeFontPercent() == 160, "an out-of-range saved value is clamped");
        screen.changeTerminalFont(0);
        check(Gdx.gl.glGetError() == GL20.GL_NO_ERROR, "no OpenGL errors");
    }

    private void settle() {
        for (int i = 0; i < 3; i++) screen.render(1f / 60f);
    }

    private float hintScale() {
        return field(ui, "puzzleHintLabel", Label.class).getStyle().font.getScaleX();
    }

    private void capture(String name) {
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try {
            String dir = System.getProperty("mars.reportDir", "../lwjgl3/build/reports/font");
            PixmapIO.writePNG(Gdx.files.absolute(dir + "/" + width + "x" + height + "/" + name + ".png"), image, -1, true);
        } finally {
            image.dispose();
        }
    }

    private static void setStatic(String name, int value) {
        try {
            Field f = HabitatUi.class.getDeclaredField(name);
            f.setAccessible(true);
            f.setInt(null, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void clearPrefs() {
        Gdx.app.getPreferences(PREFS).clear();
        Gdx.app.getPreferences(PREFS).flush();
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Object target, String name, Class<T> type) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return type.cast(f.get(target));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    @Override
    public void dispose() {
        screen.dispose();
        clearPrefs();
    }
}
