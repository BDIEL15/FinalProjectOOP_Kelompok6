package com.marsreboot.habitat;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.marsreboot.ExitConfirmationHost;
import com.marsreboot.dialogue.DialogueGraphics;
import com.marsreboot.dialogue.DialogueLoader;
import com.marsreboot.dialogue.DialogueOverlay;
import com.marsreboot.dialogue.DialoguePlayer;
import com.marsreboot.dialogue.DialogueScript;
import com.marsreboot.dialogue.PuzzleStory;
import com.marsreboot.runtime.PythonRuntime;
import com.marsreboot.runtime.RunCoordinator;

/**
 * Lifecycle, smooth follow camera framing, world click-to-rover routing, and UI layering.
 */
public final class HabitatScreen extends ScreenAdapter implements ExitConfirmationHost {
    private final HabitatWorld world;
    private final ExtendViewport viewport;
    private final FollowCamera followCamera;
    private final HabitatRenderer renderer;
    private final RunCoordinator coordinator;
    private final HabitatUi ui;
    private final HabitatInput input;
    private final InputMultiplexer processors;
    private final DialoguePlayer dialogue = new DialoguePlayer(() -> SoundBank.play(SoundBank.Sfx.BLIP));
    /** Both are null when the story is off or could not be loaded. */
    private PuzzleStory story;
    private DialogueOverlay dialogueOverlay;
    private boolean dialogueShown;
    private final EndingTrigger endingTrigger = new EndingTrigger();
    private Runnable endingAction;

    /** The game's habitat with local progress saving enabled (used by MarsRebootGame). */
    public static HabitatScreen forGame(ScoreBackendClient scoreBackend, String progressPrefsName) {
        return new HabitatScreen(scoreBackend, true, new LocalProgressStore(progressPrefsName));
    }

    /** The game's habitat, with puzzle dialogue. */
    public HabitatScreen(ScoreBackendClient scoreBackend) {
        this(scoreBackend, true, LocalProgressStore.disabled());
    }

    /** Habitat without dialogue, for checks that drive the puzzles directly. */
    public HabitatScreen() {
        this(new ScoreBackendClient(), false, LocalProgressStore.disabled());
    }

    /** Also used by checks that need their own server. */
    HabitatScreen(ScoreBackendClient scoreBackend, boolean withStory) {
        this(scoreBackend, withStory, LocalProgressStore.disabled());
    }

    private HabitatScreen(ScoreBackendClient scoreBackend, boolean withStory, LocalProgressStore progressStore) {
        world = new HabitatWorld();
        viewport = new ExtendViewport(HabitatWorld.CAMERA_WIDTH, HabitatWorld.CAMERA_HEIGHT);
        followCamera = new FollowCamera();
        renderer = new HabitatRenderer();
        coordinator = new RunCoordinator(PythonRuntime.bundled());
        ui = new HabitatUi(world, coordinator, scoreBackend, progressStore);
        ui.setResetViewAction(followCamera::resetView);
        input = new HabitatInput(world, viewport, ui, coordinator::view, renderer, followCamera);
        processors = new InputMultiplexer(input, ui.stage());
        if (withStory) loadStory();
    }

    private void loadStory() {
        try {
            DialogueScript script = DialogueLoader.parse(
                DialogueGraphics.resolve("dialogue/puzzles.json").readString("UTF-8"));
            dialogueOverlay = new DialogueOverlay(dialogue, ui::isExitConfirmationOpen);
            story = new PuzzleStory(script, dialogue);
            processors.addProcessor(0, dialogueOverlay);
            ui.enableStory(() -> {
                RunCoordinator.View view = coordinator.view();
                story.replay(view.puzzle(), view.completed());
            });
        } catch (RuntimeException e) {
            // The story is optional: a broken or missing asset must not block the puzzles.
            Gdx.app.error("Dialogue", "Puzzle dialogue could not be loaded", e);
        }
    }

    private void updateStory(float delta) {
        if (story == null) return;
        RunCoordinator.View view = coordinator.view();
        story.update(delta, view.puzzle(), view.status(), world.mode() == HabitatWorld.Mode.TERMINAL);
        if (dialogue.isActive() == dialogueShown) return;
        dialogueShown = dialogue.isActive();
        if (dialogueShown) {
            input.clear();
            ui.beginDialogue();
        } else {
            ui.endDialogue();
            // The dialogue blocked mouse movement, so zoom and hover need the current position.
            processors.mouseMoved(Gdx.input.getX(), Gdx.input.getY());
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(processors);
        followCamera.update(world, 0f, viewport.getWorldWidth(), viewport.getWorldHeight(), true);
    }

    @Override
    public void render(float delta) {
        input.update(delta);
        coordinator.update(delta, HabitatUi.isReducedMotion());
        ui.sync();
        updateStory(delta);
        updateEnding(delta);
        followCamera.update(world, delta, viewport.getWorldWidth(), viewport.getWorldHeight(), HabitatUi.isReducedMotion());
        applyCamera();

        ScreenUtils.clear(0.14f, 0.07f, 0.05f, 1f);
        renderer.draw(
            world,
            viewport,
            coordinator.view(),
            delta,
            input.isRoverHovered(),
            input.isPanelHovered(),
            input.isPlayerHovered(),
            followCamera
        );
        ui.positionEmoteMenu(viewport);
        ui.draw(delta);
        if (dialogueOverlay != null) dialogueOverlay.render(delta, HabitatUi.isReducedMotion());
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        viewport.update(width, height, false);
        followCamera.update(world, 0f, viewport.getWorldWidth(), viewport.getWorldHeight(), true);
        applyCamera();
        ui.resize(width, height);
        if (dialogueOverlay != null) dialogueOverlay.resize(width, height);
    }

    private void applyCamera() {
        OrthographicCamera camera = (OrthographicCamera) viewport.getCamera();
        camera.zoom = followCamera.zoom();
        camera.position.set(followCamera.camX(), followCamera.camY(), 0f);
        camera.update();
    }

    @Override
    public void pause() {
        input.clear();
        if (dialogueOverlay != null) dialogueOverlay.releaseKeys();
    }

    @Override
    public void hide() {
        input.clear();
        coordinator.close();
        if (Gdx.input.getInputProcessor() == processors) {
            Gdx.input.setInputProcessor(null);
        }
        ui.stage().unfocusAll();
    }

    public RunCoordinator.View puzzleView() { return coordinator.view(); }

    /** One step larger (+1), smaller (-1) or 100% (0) for the terminal text; also used by checks. */
    public void changeTerminalFont(int direction) { ui.changeTerminalFont(direction); }

    /** Height of one code line, for checks. */
    public float codeLineHeight() { return ui.codeLineHeight(); }

    /** The rescue bar's current text, for checks. */
    public String rescueText() { return ui.rescueText(); }

    /**
     * Plays the ending once every puzzle is done and the habitat is quiet (see {@link EndingTrigger}).
     * The game sets it only while the player has not seen the ending yet.
     */
    public void setEndingAction(Runnable action) {
        endingAction = action;
    }

    private void updateEnding(float delta) {
        if (endingAction == null) return;
        boolean allDone = RescueProgress.of(coordinator.completedPuzzles()).isComplete();
        // While the terminal is open the player may be typing; the ending waits until it is closed.
        boolean busy = dialogue.isActive() || !coordinator.view().canRun() || ui.isExitConfirmationOpen()
            || world.mode() == HabitatWorld.Mode.TERMINAL;
        if (!endingTrigger.update(delta, allDone, busy)) return;
        Runnable action = endingAction;
        endingAction = null;
        // The action replaces this screen, so run it after the current frame.
        Gdx.app.postRunnable(action);
    }

    /** Lets the HUD Keluar button go back to the title screen instead of closing the game. */
    public void setReturnToTitleAction(Runnable action) {
        ui.setReturnToTitleAction(action);
    }

    @Override
    public void showExitConfirmation() {
        input.clear();
        ui.showExitConfirmation();
    }

    @Override
    public void dispose() {
        hide();
        if (dialogueOverlay != null) dialogueOverlay.dispose();
        ui.dispose();
        renderer.dispose();
    }
}
