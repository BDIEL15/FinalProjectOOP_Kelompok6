package com.marsreboot.habitat;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.TextArea;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.marsreboot.dialogue.DialogueLoader;
import com.marsreboot.dialogue.DialogueOverlay;
import com.marsreboot.dialogue.DialoguePlayer;
import com.marsreboot.dialogue.DialogueScript;
import com.marsreboot.dialogue.DialogueScript.Line;
import com.marsreboot.runtime.PuzzleDefinition;
import com.marsreboot.runtime.RunCoordinator.Status;
import java.util.List;

/**
 * Real GL and real Python check of puzzle dialogue: P1 from introduction to ending and on to P2,
 * input locking, and every line of P1-P5 inside its panel. Never saves the player's settings.
 */
public final class DialogueDesktopCheck extends ApplicationAdapter {
    private static final float STEP = 1f / 60f;
    private static final String DRAFT = "harvest()\nmove('east')\nharvest()";
    private static int width;
    private static int height;
    private static int checks;
    private static Throwable failure;

    private HabitatScreen screen;
    private HabitatUi ui;
    private HabitatWorld world;
    private DialoguePlayer player;
    private DialogueOverlay overlay;
    private DialogueScript script;
    private InputProcessor input;
    private TextArea editor;
    private long started;
    private int phase;

    public static void main(String[] args) {
        width = Integer.parseInt(args[0]);
        height = Integer.parseInt(args[1]);
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Mars - dialogue desktop check");
        config.setWindowedMode(width, height);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new DialogueDesktopCheck(), config);
        if (failure != null) throw new AssertionError("Dialogue desktop check failed", failure);
        System.out.println("PASS: " + checks + " dialogue desktop assertions at " + width + "x" + height
            + " (real OpenGL and Python).");
    }

    @Override
    public void create() {
        SoundBank.setMuted(true);
        screen = new HabitatScreen(new ScoreBackendClient());
        screen.show();
        screen.resize(width, height);
        ui = field(screen, "ui", HabitatUi.class);
        world = field(screen, "world", HabitatWorld.class);
        player = field(screen, "dialogue", DialoguePlayer.class);
        overlay = field(screen, "dialogueOverlay", DialogueOverlay.class);
        script = DialogueLoader.parse(Gdx.files.internal("dialogue/puzzles.json").readString("UTF-8"));
        input = Gdx.input.getInputProcessor();
        editor = ui.stage().getRoot().findActor("puzzleEditor");
    }

    @Override
    public void render() {
        try {
            if (phase == 0) {
                introductionAndInput();
                openExitOverDialogue();
                next();
                return;
            }
            screen.render(Gdx.graphics.getDeltaTime());
            if (phase == 1) {
                // The confirmation closes through postRunnable, which needs real application frames.
                if (ui.isExitConfirmationOpen()) {
                    if (seconds() > 5) throw new AssertionError("Esc does not close the confirmation");
                    return;
                }
                closeDialogue();
                editor.setText(DRAFT);
                click("runPuzzle");
                next();
                return;
            }
            check(screen.puzzleView().status() != Status.ERROR, "Python runs: " + screen.puzzleView().message());
            if (!player.isActive()) {
                if (seconds() > 20) throw new AssertionError("no ending: " + screen.puzzleView());
                return;
            }
            endingAndNextPuzzle();
            smallestTerminal();
            storyWithWindowsClosed();
            jumpAndZoom();
            reducedMotion();
            everyLine();
            check(Gdx.gl.glGetError() == GL20.GL_NO_ERROR, "no OpenGL errors");
            Gdx.app.exit();
        } catch (Throwable t) {
            failure = t;
            Gdx.app.exit();
        }
    }

    private void introductionAndInput() {
        frames(0.5f);
        check(!player.isActive(), "nothing plays while exploring");
        input.keyDown(Keys.D);
        frames(0.2f);
        world.openRoverTerminal();
        frames(0.1f);
        check(player.line() == firstLine(PuzzleDefinition.ONE, true), "opening the terminal introduces P1");
        check(ui.stage().getKeyboardFocus() != editor, "the editor is released"); // a Window may take the empty focus
        String draft = editor.getText();
        press(Keys.X, 'x');
        check(editor.getText().equals(draft), "typing does not reach the editor");
        capture("p1-typing");
        press(Keys.SPACE, ' ');
        check(!player.isTyping(), "Space completes the text");
        press(Keys.ENTER, '\n');
        check(player.line().speaker() == DialogueScript.Speaker.ROVER, "Enter shows the next line");
        Gdx.input.getInputProcessor().touchDown(width / 2, height / 2, 0, Buttons.LEFT);
        check(!player.isTyping(), "a click completes the text");
        screen.resize(700, 700);
        frames(0.1f);
        screen.resize(width, height);
        screen.pause();
        while (player.isActive()) {
            // The press that closes the dialogue must not type into the editor.
            input.keyDown(Keys.SPACE);
            frames(STEP);
            input.keyTyped(' ');
            input.keyUp(Keys.SPACE);
        }
        frames(0.1f);
        check(editor.getText().equals(draft), "the closing key does not change the draft");
        check(ui.stage().getKeyboardFocus() == editor, "focus returns to the editor");
        press(Keys.X, 'x');
        check(editor.getText().length() == draft.length() + 1, "typing works again");
        editor.setText(draft);

        world.closePanel();
        float before = world.x();
        frames(0.3f);
        check(Math.abs(world.x() - before) < 0.5f, "a movement key held before the dialogue is let go");
        input.keyUp(Keys.D);
        world.openRoverTerminal();
        frames(0.2f);
        check(!player.isActive(), "the introduction plays once");
    }

    private void next() {
        phase++;
        started = System.nanoTime();
    }

    private double seconds() {
        return (System.nanoTime() - started) / 1e9;
    }

    private void openExitOverDialogue() {
        click("puzzleStory");
        frames(0.1f);
        check(player.line() == firstLine(PuzzleDefinition.ONE, true), "the story button replays the introduction");
        screen.showExitConfirmation();
        frames(0.6f);
        Line line = player.line();
        press(Keys.SPACE, ' ');
        check(player.line() == line, "the exit confirmation takes input first");
        capture("exit-over-dialogue");
        input.keyDown(Keys.ESCAPE);
        input.keyUp(Keys.ESCAPE);
    }

    private void closeDialogue() {
        check(player.isActive(), "Esc closes only the confirmation");
        press(Keys.ESCAPE, (char) 27);
        frames(0.1f);
        check(!player.isActive(), "Esc closes the dialogue");
        check(world.mode() == HabitatWorld.Mode.TERMINAL, "the terminal stays open");
        capture("terminal-story-button");
    }

    private void endingAndNextPuzzle() {
        check(player.line() == firstLine(PuzzleDefinition.ONE, false), "the ending follows a real success");
        check(screen.puzzleView().completed(), "progress is kept");
        frames(1.5f);
        capture("p1-ending");
        press(Keys.ESCAPE, (char) 27);
        frames(0.1f);
        check(editor.getText().equals(DRAFT), "the draft is unchanged after the ending");
        click("selectPuzzle2");
        frames(0.1f);
        check(player.line() == firstLine(PuzzleDefinition.TWO, true), "P2 is introduced");
        press(Keys.ESCAPE, (char) 27);
        click("selectPuzzle1");
        frames(0.1f);
        check(!player.isActive() && screen.puzzleView().completed(), "returning to P1 repeats nothing");
        click("puzzleStory");
        frames(0.1f);
        press(Keys.ESCAPE, (char) 27);
        check(player.line() == firstLine(PuzzleDefinition.ONE, false), "a solved puzzle also replays its ending");
        press(Keys.ESCAPE, (char) 27);
        frames(0.1f);
    }

    private void smallestTerminal() {
        Window terminal = field(ui, "terminal", Window.class);
        float oldWidth = terminal.getWidth();
        float oldHeight = terminal.getHeight();
        terminal.setSize(1f, 1f);
        frames(0.1f); // the UI restores its own minimum size
        check(terminal.getWidth() > 100f, "the terminal keeps a minimum size");
        capture("terminal-smallest");
        click("puzzleStory");
        frames(0.1f);
        check(player.isActive(), "the story button works in the smallest terminal");
        press(Keys.ESCAPE, (char) 27);
        press(Keys.ESCAPE, (char) 27);
        terminal.setSize(oldWidth, oldHeight);
        frames(0.1f);
    }

    /** The story button is in the dock, so it does not depend on which windows are open. */
    private void storyWithWindowsClosed() {
        MarsWindow code = field(ui, "terminal", MarsWindow.class);
        MarsWindow mission = field(ui, "missionWindow", MarsWindow.class);
        click("minimizeCode");
        click("dockMission");
        frames(0.1f);
        check(code.isMinimized() && !mission.isVisible(), "Code is minimized and Mission is closed");
        click("puzzleStory");
        frames(0.1f);
        check(player.isActive(), "the story opens without those windows");
        capture("story-windows-closed");
        press(Keys.ESCAPE, (char) 27);
        press(Keys.ESCAPE, (char) 27);
        frames(0.1f);
        check(code.isMinimized() && ui.stage().getKeyboardFocus() != editor, "a minimized editor does not take the keyboard");
        click("dockMission");
        click("dockCode");
        frames(0.1f);
        check(!code.isMinimized() && mission.isVisible(), "the windows come back");
    }

    /** Space and scrolling belong to the dialogue while it is open, then to the map again. */
    private void jumpAndZoom() {
        FollowCamera camera = field(screen, "followCamera", FollowCamera.class);
        world.closePanel();
        frames(0.2f);
        player.play(List.of(script.before(PuzzleDefinition.ONE).get(0)));
        frames(0.1f);
        float zoom = camera.zoom();
        input.mouseMoved(1, 1);
        input.scrolled(0f, 3f);
        frames(0.5f);
        check(Math.abs(camera.zoom() - zoom) < 0.0001f, "scrolling does not zoom the map behind the dialogue");
        press(Keys.SPACE, ' ');
        frames(0.1f);
        check(player.isActive() && !world.isAirborne(), "Space completes the text without a jump");
        input.keyDown(Keys.SPACE);
        frames(0.2f);
        check(!player.isActive() && !world.isAirborne(), "the Space that closes the dialogue does not jump");
        input.keyUp(Keys.SPACE);
        frames(0.2f);
        check(!world.isAirborne(), "releasing Space does not jump");
        HabitatInput mapInput = field(screen, "input", HabitatInput.class);
        check(field(mapInput, "pointerX", Integer.class) == Gdx.input.getX()
            && field(mapInput, "pointerY", Integer.class) == Gdx.input.getY(),
            "the map knows the mouse position again after the dialogue");
        input.keyDown(Keys.SPACE);
        input.keyUp(Keys.SPACE);
        frames(0.2f);
        check(world.isAirborne(), "the next Space jumps");
        frames(2f);
        input.mouseMoved(width / 2, height / 2);
        input.scrolled(0f, 3f);
        frames(0.5f);
        check(Math.abs(camera.zoom() - zoom) > 0.01f, "scrolling zooms again");
        camera.resetView();
        world.openRoverTerminal();
        frames(0.5f);
    }

    /** The talking portrait moves normally and stays still with reduced motion. */
    private void reducedMotion() throws ReflectiveOperationException {
        // Set directly, because the public setter also saves the player's settings.
        var setting = HabitatUi.class.getDeclaredField("reducedMotion");
        setting.setAccessible(true);
        boolean old = setting.getBoolean(null);
        try {
            setting.setBoolean(null, false);
            check(portraitMovesWhileTalking(), "the talking portrait moves normally");
            setting.setBoolean(null, true);
            check(!portraitMovesWhileTalking(), "the talking portrait stays still with reduced motion");
        } finally {
            setting.setBoolean(null, old);
        }
    }

    private boolean portraitMovesWhileTalking() {
        player.play(script.before(PuzzleDefinition.ONE));
        int[] first = null;
        boolean moved = false;
        for (int i = 0; i < 12; i++) {
            frames(0.06f);
            check(player.isTyping(), "text is still typing");
            int[] portrait = portraitPixels();
            if (first == null) first = portrait;
            moved |= !java.util.Arrays.equals(first, portrait);
        }
        player.skip();
        frames(STEP);
        return moved;
    }

    /** Samples only opaque face and hair; the dimmed habitat around them keeps animating. */
    private int[] portraitPixels() {
        float scale = height / 600f;
        Pixmap image = Pixmap.createFromFrameBuffer(Math.round(145 * scale), Math.round(270 * scale),
            Math.round(75 * scale), Math.round(125 * scale));
        try {
            int[] pixels = new int[image.getWidth() * image.getHeight()];
            for (int i = 0; i < pixels.length; i++) pixels[i] = image.getPixel(i % image.getWidth(), i / image.getWidth());
            return pixels;
        } finally {
            image.dispose();
        }
    }

    private void everyLine() {
        for (PuzzleDefinition puzzle : PuzzleDefinition.values()) {
            for (boolean before : new boolean[] {true, false}) {
                List<Line> lines = before ? script.before(puzzle) : script.after(puzzle);
                player.play(lines);
                for (int i = 0; i < lines.size(); i++) {
                    player.advance();
                    frames(STEP);
                    check(player.line() == lines.get(i), "shows each line in order");
                    check(overlay.currentLineFits(), "line fits its panel: " + lines.get(i).text());
                    if (before) capture("p" + puzzle.number() + "-line" + (i + 1));
                    player.advance();
                }
                frames(STEP);
            }
        }
        check(!player.isActive(), "all conversations end");
    }

    private Line firstLine(PuzzleDefinition puzzle, boolean before) {
        // The screen parsed its own copy, so compare with the player's line by value.
        Line expected = before ? script.before(puzzle).get(0) : script.after(puzzle).get(0);
        return expected.equals(player.line()) ? player.line() : expected;
    }

    private void frames(float seconds) {
        for (int i = 0; i < Math.max(1, Math.round(seconds / STEP)); i++) screen.render(STEP);
    }

    private void press(int key, char typed) {
        input.keyDown(key);
        input.keyTyped(typed);
        input.keyUp(key);
    }

    private void click(String name) {
        Actor button = ui.stage().getRoot().findActor(name);
        check(button != null && button.ascendantsVisible(), "visible button: " + name);
        Vector2 point = button.localToStageCoordinates(new Vector2(button.getWidth() / 2, button.getHeight() / 2));
        check(ui.stage().hit(point.x, point.y, true).isDescendantOf(button), "button can be clicked: " + name);
        ui.stage().stageToScreenCoordinates(point);
        input.touchDown(Math.round(point.x), Math.round(point.y), 0, Buttons.LEFT);
        input.touchUp(Math.round(point.x), Math.round(point.y), 0, Buttons.LEFT);
    }

    private void capture(String name) {
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try {
            String dir = System.getProperty("mars.reportDir", "../lwjgl3/build/reports/dialogue");
            PixmapIO.writePNG(Gdx.files.absolute(dir + "/" + width + "x" + height + "/" + name + ".png"), image, -1, true);
        } finally {
            image.dispose();
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    private static <T> T field(Object target, String name, Class<T> type) {
        try {
            var field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(target));
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    @Override
    public void dispose() {
        if (screen != null) screen.dispose();
    }
}
