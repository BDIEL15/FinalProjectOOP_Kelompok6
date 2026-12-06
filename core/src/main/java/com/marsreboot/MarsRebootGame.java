package com.marsreboot;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import com.marsreboot.cutscene.CutsceneScreen;
import com.marsreboot.habitat.ScoreBackendClient;
import com.marsreboot.habitat.HabitatScreen;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class MarsRebootGame extends Game {
    private static final String INTRO_SCRIPT = "cutscene/intro.json";
    private static final String INTRO_SEEN = "introSeen";

    private final ScoreBackendClient scoreBackend = new ScoreBackendClient();
    private final String preferencesName;

    public MarsRebootGame() {
        this("mars-reboot-settings");
    }

    /** Lets desktop checks keep their progress away from the player's settings. */
    MarsRebootGame(String preferencesName) {
        this.preferencesName = preferencesName;
    }

    @Override
    public void create() {
        setScreen(new TitleScreen(this::showHome));
    }

    /** Title screen -> Home (login/tamu/setelan) -> intro (first time) -> Habitat. */
    void showHome() {
        switchTo(new HomeScreen(this, scoreBackend));
    }

    /** Plays the intro before the first mission; later missions start directly. */
    public void startMission() {
        if (preferences().getBoolean(INTRO_SEEN, false)) enterHabitat();
        else playIntro(this::enterHabitat);
    }

    /** Replays the intro from Home, then returns there. */
    public void replayIntro() {
        playIntro(this::showHome);
    }

    private void playIntro(Runnable next) {
        Screen intro;
        try {
            intro = new CutsceneScreen(INTRO_SCRIPT, () -> {
                preferences().putBoolean(INTRO_SEEN, true).flush();
                next.run();
            });
        } catch (RuntimeException e) {
            // The story is optional: a broken or missing asset must not block the game.
            Gdx.app.error("Cutscene", "Intro could not be loaded", e);
            next.run();
            return;
        }
        switchTo(intro);
    }

    private void enterHabitat() {
        switchTo(HabitatScreen.forGame(scoreBackend, preferencesName + "-progress"));
    }

    private void switchTo(Screen next) {
        Screen oldScreen = getScreen();
        setScreen(next);

        if (oldScreen != null) {
            oldScreen.dispose();
        }
    }

    private Preferences preferences() {
        return Gdx.app.getPreferences(preferencesName);
    }

    public void requestExitConfirmation() {
        Gdx.app.postRunnable(() -> {
            if (getScreen() instanceof ExitConfirmationHost host) {
                host.showExitConfirmation();
            } else {
                Gdx.app.exit();
            }
        });
    }

    @Override
    public void dispose() {
        if (screen != null) {
            screen.hide();
            screen.dispose();
        }
    }
}
