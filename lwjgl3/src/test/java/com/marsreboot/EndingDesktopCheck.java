package com.marsreboot;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.marsreboot.cutscene.CutsceneLoader;
import com.marsreboot.cutscene.CutsceneScreen;
import com.marsreboot.habitat.HabitatScreen;
import com.marsreboot.habitat.LocalProgressStore;
import com.marsreboot.habitat.SoundBank;
import com.marsreboot.runtime.PuzzleDefinition;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;

/**
 * Real GL check of the ending: screenshots of every shot, the rescue bar, and the flow
 * habitat (all puzzles done) -> ending -> habitat, then the replay from Home.
 * Uses its own preferences files and never touches the player's progress.
 */
public final class EndingDesktopCheck extends ApplicationAdapter {
    private static final String PREFERENCES = "mars-reboot-ending-check";
    private static final String SCRIPT = "cutscene/ending.json";
    private static final float[] MOMENTS = {0.35f, 0.8f};
    private static int width;
    private static int height;
    private static int checks;
    private static Throwable failure;

    private final Deque<Runnable> steps = new ArrayDeque<>();
    private MarsRebootGame game;

    public static void main(String[] args) {
        width = Integer.parseInt(args[0]);
        height = Integer.parseInt(args[1]);
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Mars - ending desktop check");
        config.setWindowedMode(width, height);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new EndingDesktopCheck(), config);
        if (failure != null) throw new AssertionError("Ending desktop check failed", failure);
        System.out.println("PASS: " + checks + " ending desktop assertions at " + width + "x" + height + " (real OpenGL).");
    }

    @Override
    public void create() {
        SoundBank.setMuted(true);
        steps.add(this::captureShots);
        steps.add(this::partialProgress);
        for (int i = 0; i < 30; i++) steps.add(() -> {});
        steps.add(() -> {
            screenIs(HabitatScreen.class, "a player with some puzzles left stays in the habitat");
            check(habitat().rescueText().equals("KAPAL PENYELAMAT • 1/" + PuzzleDefinition.values().length),
                "the rescue bar counts the finished puzzle: " + habitat().rescueText());
            capture("habitat-bar-partial");
            allDone();
        });
        // EndingTrigger waits 2 s of quiet habitat; 60 fps -> about 120 frames.
        for (int i = 0; i < 20; i++) steps.add(() -> {});
        steps.add(() -> {
            screenIs(HabitatScreen.class, "the ending waits for a quiet moment first");
            check(habitat().rescueText().contains("SIAP MENJEMPUT"), "a full bar says the ship is ready");
            capture("habitat-bar-full");
        });
        for (int i = 0; i < 180; i++) steps.add(() -> {
            if (!(game.getScreen() instanceof CutsceneScreen)) return;
            steps.clear();
            steps.add(this::endingPlays);
        });
        steps.add(() -> check(false, "the ending started within about 3 s of a quiet habitat"));
    }

    private void endingPlays() {
        check(!game.hasSeenEnding(), "the ending is not marked seen before it finishes");
        key(Keys.ESCAPE);
        steps.add(() -> {});
        steps.add(() -> {
            screenIs(HabitatScreen.class, "after the ending the player is back in the habitat");
            check(game.hasSeenEnding(), "the ending is remembered as seen");
        });
        for (int i = 0; i < 200; i++) steps.add(() -> check(game.getScreen() instanceof HabitatScreen,
            "the ending does not play again in the new habitat"));
        steps.add(() -> {
            game.showHome();
            game.replayEnding();
        });
        steps.add(() -> {
            screenIs(CutsceneScreen.class, "Home replays the ending");
            for (int i = 0; i < 40; i++) key(Keys.SPACE);
        });
        steps.add(() -> {});
        steps.add(() -> {
            screenIs(HomeScreen.class, "the replay returns to Home");
            check(Gdx.gl.glGetError() == GL20.GL_NO_ERROR, "no OpenGL errors");
        });
    }

    private void captureShots() {
        CutsceneScreen screen = new CutsceneScreen(SCRIPT, () -> {});
        screen.resize(width, height);
        var script = CutsceneLoader.parse(Gdx.files.internal(SCRIPT).readString("UTF-8"), path -> true);
        for (int shot = 0; shot < script.shots().size(); shot++) {
            check(screen.timeline().shotIndex() == shot, "reached ending shot " + (shot + 1));
            float length = script.shots().get(shot).duration();
            for (float moment : MOMENTS) {
                screen.timeline().update(length * moment - screen.timeline().shotTime());
                screen.render(0f);
                capture("ending-" + (shot + 1) + (moment < 0.5f ? "a" : "b"));
            }
            screen.timeline().update(length - screen.timeline().shotTime() + 0.001f);
        }
        check(screen.timeline().isFinished(), "the ending plays to the end");
        screen.dispose();
    }

    /** A guest who watched the intro and finished only P1. */
    private void partialProgress() {
        clearPreferences();
        Gdx.app.getPreferences(PREFERENCES).putBoolean(IntroRecord.GUEST_KEY, true).flush();
        new LocalProgressStore(PREFERENCES + "-progress").saveCompleted(null, EnumSet.of(PuzzleDefinition.ONE));
        game = new MarsRebootGame(PREFERENCES);
        game.create();
        game.startMission();
    }

    /** The same guest with every puzzle done, entering the habitat again. */
    private void allDone() {
        new LocalProgressStore(PREFERENCES + "-progress").saveCompleted(null, EnumSet.allOf(PuzzleDefinition.class));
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

    private HabitatScreen habitat() {
        return (HabitatScreen) game.getScreen();
    }

    private void screenIs(Class<?> type, String message) {
        check(type.isInstance(game.getScreen()), message + ", was " + game.getScreen().getClass().getSimpleName());
    }

    private static void key(int keycode) {
        Gdx.input.getInputProcessor().keyDown(keycode);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    private void capture(String name) {
        if (game != null) game.render();
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try {
            String dir = System.getProperty("mars.reportDir", "../lwjgl3/build/reports/ending");
            PixmapIO.writePNG(Gdx.files.absolute(dir + "/" + width + "x" + height + "/" + name + ".png"), image, -1, true);
        } finally {
            image.dispose();
        }
    }

    private static void clearPreferences() {
        for (String name : new String[] {PREFERENCES, PREFERENCES + "-progress"}) {
            Gdx.app.getPreferences(name).clear();
            Gdx.app.getPreferences(name).flush();
        }
    }

    @Override
    public void dispose() {
        if (game != null) game.dispose();
        clearPreferences();
    }
}
