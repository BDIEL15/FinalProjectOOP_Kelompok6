package com.marsreboot;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import com.marsreboot.cutscene.CutsceneScreen;
import com.marsreboot.habitat.ScoreBackendClient;
import com.marsreboot.habitat.HabitatScreen;
import com.marsreboot.runtime.PuzzleDefinition;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class MarsRebootGame extends Game {
    private static final String INTRO_SCRIPT = "cutscene/intro.json";
    private static final String ENDING_SCRIPT = "cutscene/ending.json";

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
        showTitle(false);
    }

    /**
     * Title screen with the Mulai/Keluar menu. {@code returning} (from the in-game Keluar buttons)
     * skips the intro animation; the login and saved progress stay.
     */
    public void showTitle(boolean returning) {
        switchTo(new TitleScreen(this::showHome, () -> Gdx.app.exit(), returning));
    }

    /** Title screen -> Home (login/tamu/setelan) -> intro (first time) -> Habitat. */
    void showHome() {
        switchTo(new HomeScreen(this, scoreBackend));
    }

    /**
     * Plays the intro before the first mission of this account (or of a guest on this device);
     * later missions, and accounts that have played before, start directly.
     */
    public void startMission() {
        if (introRecord().seen(scoreBackend.getUsername())) enterHabitat();
        else playIntro(this::enterHabitat);
    }

    /**
     * Called after login. An account that already has progress on the server has played before,
     * maybe on another computer, so it does not get the intro again.
     */
    void recordAccountProgress(String account, boolean hasServerProgress) {
        if (account != null && hasServerProgress) introRecord().markSeen(account);
    }

    /** Replays the intro from Home, then returns there. */
    public void replayIntro() {
        playIntro(this::showHome);
    }

    private void playIntro(Runnable next) {
        playCutscene(INTRO_SCRIPT, introRecord(), next);
    }

    /** Whether the current player (account or guest) has watched the ending; Home offers a replay. */
    boolean hasSeenEnding() {
        return endingRecord().seen(scoreBackend.getUsername());
    }

    /** Whether the current player has finished every puzzle (saved progress), so the ending can be replayed. */
    boolean allPuzzlesDone() {
        var done = new com.marsreboot.habitat.LocalProgressStore(preferencesName + "-progress")
            .loadCompleted(scoreBackend.getUsername());
        return com.marsreboot.habitat.RescueProgress.of(done).isComplete();
    }

    /** Replays the ending from Home, then returns there. */
    void replayEnding() {
        playCutscene(ENDING_SCRIPT, endingRecord(), this::showHome);
    }

    private void playCutscene(String script, IntroRecord record, Runnable next) {
        Screen cutscene;
        try {
            String viewer = scoreBackend.getUsername();
            cutscene = new CutsceneScreen(script, () -> {
                record.markSeen(viewer);
                next.run();
            });
        } catch (RuntimeException e) {
            // The story is optional: a broken or missing asset must not block the game.
            Gdx.app.error("Cutscene", script + " could not be loaded", e);
            // Without this the habitat would start the broken ending again every few seconds.
            if (script.equals(ENDING_SCRIPT)) record.markSeen(scoreBackend.getUsername());
            next.run();
            return;
        }
        switchTo(cutscene);
    }

    private void enterHabitat() {
        HabitatScreen habitat = HabitatScreen.forGame(scoreBackend, preferencesName + "-progress");
        habitat.setReturnToTitleAction(() -> showTitle(true));
        // After the ending (and credits) the player is back in the habitat to keep playing.
        if (!hasSeenEnding()) habitat.setEndingAction(() -> {
            // The player may have left for the title screen in the same frame.
            if (getScreen() == habitat) playCutscene(ENDING_SCRIPT, endingRecord(), this::enterHabitat);
        });
        switchTo(habitat);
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

    private IntroRecord introRecord() {
        return new IntroRecord(seenStore());
    }

    private IntroRecord endingRecord() {
        return IntroRecord.ending(seenStore(), PuzzleDefinition.values().length);
    }

    private IntroRecord.Store seenStore() {
        Preferences prefs = preferences();
        return new IntroRecord.Store() {
            @Override
            public boolean get(String key) {
                return prefs.getBoolean(key, false);
            }

            @Override
            public void put(String key) {
                prefs.putBoolean(key, true).flush();
            }
        };
    }

    SavedLogin savedLogin() {
        Preferences prefs = preferences();
        return new SavedLogin(new SavedLogin.Store() {
            @Override
            public String get(String key) {
                return prefs.getString(key, "");
            }

            @Override
            public void put(String key, String value) {
                prefs.putString(key, value).flush();
            }

            @Override
            public void remove(String key) {
                prefs.remove(key);
                prefs.flush();
            }
        });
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
