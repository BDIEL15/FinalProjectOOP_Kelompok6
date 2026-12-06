package com.marsreboot;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.marsreboot.cutscene.CutsceneScreen;
import com.marsreboot.habitat.HabitatScreen;
import com.marsreboot.habitat.HabitatUi;
import com.marsreboot.habitat.SoundBank;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Real GL check of the intro: screenshots of every shot, controls, and the Home, intro and Habitat flow.
 * Uses its own preferences file and never saves the player's settings.
 */
public final class CutsceneDesktopCheck extends ApplicationAdapter {
    private static final String PREFERENCES = "mars-reboot-cutscene-check";
    private static final int SHOTS = 8;
    private static final float[] MOMENTS = {0.35f, 0.8f};
    private static int width;
    private static int height;
    private static int checks;
    private static Throwable failure;

    /** One step runs per frame, so deferred screen changes finish between steps. */
    private final Deque<Runnable> steps = new ArrayDeque<>();
    private MarsRebootGame game;

    public static void main(String[] args) {
        width = Integer.parseInt(args[0]);
        height = Integer.parseInt(args[1]);
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Mars - cutscene desktop check");
        config.setWindowedMode(width, height);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new CutsceneDesktopCheck(), config);
        if (failure != null) throw new AssertionError("Cutscene desktop check failed", failure);
        System.out.println("PASS: " + checks + " cutscene desktop assertions at " + width + "x" + height + " (real OpenGL).");
    }

    @Override
    public void create() {
        SoundBank.setMuted(true);
        steps.add(() -> captureShots(false, "normal"));
        steps.add(() -> captureShots(true, "reduced"));
        steps.add(this::controls);
        steps.add(this::startGame);
        steps.add(() -> {
            screenIs(CutsceneScreen.class, "first mission plays the intro");
            key(Keys.ESCAPE);
        });
        steps.add(() -> {}); // the screen changes after the frame that requested it
        steps.add(() -> {
            screenIs(HabitatScreen.class, "Esc continues to the habitat");
            // A login remembered from an earlier run is filled in, so the player only presses Masuk.
            game.savedLogin().remember("pilot_uji", "sandi-uji-123");
            game.showHome();
            check(homeField("usernameField").getText().equals("pilot_uji")
                && homeField("passwordField").getText().equals("sandi-uji-123"), "Home fills in the remembered login");
            capture("home");
            ((HomeScreen) game.getScreen()).showExitConfirmation();
        });
        for (int i = 0; i < 45; i++) steps.add(() -> {}); // real frames for the dialog's fade-in
        steps.add(() -> {
            capture("home-dialog");
            game.startMission();
        });
        steps.add(() -> {
            screenIs(HabitatScreen.class, "second mission starts without the intro");
            game.showHome();
            game.replayIntro();
        });
        steps.add(() -> {
            screenIs(CutsceneScreen.class, "replay plays the intro again");
            for (int i = 0; i < SHOTS * 3; i++) key(Keys.SPACE);
        });
        steps.add(() -> {});
        steps.add(() -> {
            screenIs(HomeScreen.class, "replay returns to Home");
            check(Gdx.gl.glGetError() == GL20.GL_NO_ERROR, "no OpenGL errors");
        });
    }

    private void captureShots(boolean reduced, String label) {
        setReducedMotion(reduced);
        CutsceneScreen screen = new CutsceneScreen("cutscene/intro.json", () -> {});
        screen.resize(width, height);
        for (int shot = 0; shot < SHOTS; shot++) {
            check(screen.timeline().shotIndex() == shot, "reached shot " + (shot + 1));
            float length = shotLength(shot);
            for (float moment : MOMENTS) {
                screen.timeline().update(length * moment - screen.timeline().shotTime());
                screen.render(0f);
                capture(label + "-" + (shot + 1) + (moment < 0.5f ? "a" : "b"));
            }
            screen.timeline().update(length - screen.timeline().shotTime() + 0.001f);
        }
        check(screen.timeline().isFinished(), "playback reaches the end");
        screen.dispose();
        setReducedMotion(false);
    }

    /** Measures a shot by playing a second, silent timeline up to it. */
    private static float shotLength(int shot) {
        var script = com.marsreboot.cutscene.CutsceneLoader.parse(
            Gdx.files.internal("cutscene/intro.json").readString("UTF-8"), path -> true);
        return script.shots().get(shot).duration();
    }

    private void controls() {
        int[] finished = new int[1];
        CutsceneScreen screen = new CutsceneScreen("cutscene/intro.json", () -> finished[0]++);
        screen.show();
        screen.resize(width, height);
        screen.render(0f);
        Gdx.input.getInputProcessor().touchDown(width / 2, height / 2, 0, 0);
        check(screen.timeline().shotIndex() == 1, "a click continues");
        screen.pause();
        screen.resume();
        screen.resize(700, 700);
        screen.render(0f);
        screen.resize(width, height);
        screen.render(0f);
        Gdx.input.getInputProcessor().touchDown(skipX(), 12, 0, 0);
        check(screen.timeline().isFinished(), "the skip button ends the intro");
        key(Keys.ESCAPE);
        key(Keys.SPACE);
        screen.render(0f);
        check(finished[0] == 0, "the screen change waits until after the frame");
        screen.hide();
        screen.dispose();
        steps.addFirst(() -> check(finished[0] == 1, "finishing is reported once"));
    }

    /** A point inside the skip button; wide windows have black bars at the sides. */
    private static int skipX() {
        float scale = height / 600f;
        float worldWidth = Math.min(1100f, width / scale);
        return Math.round((width + worldWidth * scale) / 2f - 40f * scale);
    }

    private void startGame() {
        Gdx.app.getPreferences(PREFERENCES).clear();
        Gdx.app.getPreferences(PREFERENCES).flush();
        game = new MarsRebootGame(PREFERENCES);
        game.create();
        game.showHome();
        game.startMission();
    }

    @Override
    public void render() {
        try {
            if (steps.isEmpty()) {
                Gdx.app.exit();
                return;
            }
            steps.removeFirst().run();
            if (game != null) game.render();
        } catch (Throwable t) {
            failure = t;
            Gdx.app.exit();
        }
    }

    private void screenIs(Class<?> type, String message) {
        check(type.isInstance(game.getScreen()), message + ", was " + game.getScreen().getClass().getSimpleName());
    }

    private static void key(int keycode) {
        Gdx.input.getInputProcessor().keyDown(keycode);
    }

    /** Sets the flag directly because the public setter also saves the player's settings. */
    private static void setReducedMotion(boolean value) {
        try {
            Field field = HabitatUi.class.getDeclaredField("reducedMotion");
            field.setAccessible(true);
            field.setBoolean(null, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private com.badlogic.gdx.scenes.scene2d.ui.TextField homeField(String name) {
        try {
            Field field = HomeScreen.class.getDeclaredField(name);
            field.setAccessible(true);
            return (com.badlogic.gdx.scenes.scene2d.ui.TextField) field.get(game.getScreen());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    private void capture(String name) {
        if (game != null) game.render();
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try {
            String dir = System.getProperty("mars.reportDir", "../lwjgl3/build/reports/cutscene");
            PixmapIO.writePNG(Gdx.files.absolute(dir + "/" + width + "x" + height + "/" + name + ".png"), image, -1, true);
        } finally {
            image.dispose();
        }
    }

    @Override
    public void dispose() {
        if (game != null) game.dispose();
        Gdx.app.getPreferences(PREFERENCES).clear();
        Gdx.app.getPreferences(PREFERENCES).flush();
    }
}
