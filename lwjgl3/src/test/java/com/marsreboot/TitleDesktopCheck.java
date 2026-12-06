package com.marsreboot;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Real GL check of the title screen: intro screenshots, skip, the Mulai/Keluar menu, the quit
 * confirmation, and the return-to-title variant that opens straight on the menu.
 */
public final class TitleDesktopCheck extends ApplicationAdapter {
    private final AtomicInteger started = new AtomicInteger();
    private final AtomicInteger quit = new AtomicInteger();
    private TitleScreen screen;
    private float elapsed;
    private float stepTime;
    private int step;
    private static Throwable failure;

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Mars - title desktop check");
        config.setWindowedMode(960, 600);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new TitleDesktopCheck(), config);
        if (failure != null) throw new AssertionError("Title desktop check failed", failure);
        System.out.println("PASS: title intro, menu, start handoff, quit confirmation and return-to-title (real OpenGL).");
    }

    @Override
    public void create() {
        open(false);
    }

    private void open(boolean returning) {
        if (screen != null) {
            screen.hide();
            screen.dispose();
        }
        screen = new TitleScreen(started::incrementAndGet, quit::incrementAndGet, returning);
        screen.show();
        screen.resize(960, 600);
        stepTime = 0f;
    }

    private void next() {
        step++;
        stepTime = 0f;
    }

    @Override
    public void render() {
        try {
            float dt = Gdx.graphics.getDeltaTime();
            elapsed += dt;
            stepTime += dt;
            screen.render(dt);
            TitleSequence seq = screen.sequence();
            switch (step) {
                case 0 -> { if (seq.time() > 0.6f) { capture("title-intro"); next(); } }
                case 1 -> { if (seq.time() > TitleSequence.LOGO_START + 0.45f) { capture("title-logo"); next(); } }
                case 2 -> {
                    if (seq.time() > TitleSequence.STORY_START + 1.6f) {
                        check(!seq.menuReady(), "menu waits for the story");
                        capture("title-story");
                        check(started.get() == 0, "does not start before the menu");
                        key(Keys.ENTER);
                        check(seq.menuReady(), "Enter during the intro skips to the menu");
                        check(started.get() == 0, "skipping does not start the game");
                        next();
                    }
                }
                case 3 -> {
                    if (stepTime > 0.9f) {
                        capture("title-menu");
                        check(screen.selectedItem() == TitleScreen.MENU_START, "Mulai selected first");
                        key(Keys.ENTER);
                        check(started.get() == 0, "start waits for the fade out");
                        next();
                    }
                }
                case 4 -> {
                    if (stepTime > TitleSequence.LEAVE + 0.2f) {
                        check(started.get() == 1, "Mulai starts exactly once after the fade");
                        key(Keys.ENTER);
                        Gdx.input.getInputProcessor().touchDown(480, 300, 0, 0);
                        check(started.get() == 1, "later input does not start twice");
                        open(true);
                        next();
                    }
                }
                case 5 -> {
                    if (stepTime > 0.6f) {
                        check(screen.sequence().menuReady(), "return-to-title opens on the menu");
                        capture("title-return");
                        key(Keys.DOWN);
                        check(screen.selectedItem() == TitleScreen.MENU_QUIT, "Down selects Keluar");
                        key(Keys.ENTER);
                        check(screen.isConfirmOpen(), "Keluar asks for confirmation");
                        next();
                    }
                }
                case 6 -> {
                    if (stepTime > 0.2f) {
                        capture("title-confirm");
                        key(Keys.ESCAPE);
                        check(!screen.isConfirmOpen() && quit.get() == 0, "Esc cancels quitting");
                        screen.showExitConfirmation();
                        check(screen.isConfirmOpen(), "window close asks for confirmation too");
                        key(Keys.RIGHT);
                        key(Keys.ENTER);
                        check(quit.get() == 0, "quit waits for the fade out");
                        next();
                    }
                }
                case 7 -> {
                    if (stepTime > TitleSequence.LEAVE + 0.2f) {
                        check(quit.get() == 1 && started.get() == 1, "Keluar closes once and does not start");
                        Gdx.app.exit();
                        next();
                    }
                }
                default -> { }
            }
            if (elapsed > 40f) throw new AssertionError("timed out at step " + step);
        } catch (Throwable t) {
            failure = t;
            Gdx.app.exit();
            step = 99;
        }
    }

    private static void key(int keycode) {
        Gdx.input.getInputProcessor().keyDown(keycode);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private void capture(String name) {
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try {
            PixmapIO.writePNG(Gdx.files.absolute(System.getProperty("mars.reportDir", "../lwjgl3/build/reports/puzzle") + "/" + name + ".png"), image, -1, true);
        } finally {
            image.dispose();
        }
    }

    @Override
    public void dispose() {
        screen.dispose();
    }
}
