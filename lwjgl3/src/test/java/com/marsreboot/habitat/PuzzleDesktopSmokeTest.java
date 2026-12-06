package com.marsreboot.habitat;

import com.badlogic.gdx.*;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextArea;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.marsreboot.runtime.RunCoordinator.Status;

/** Real GL, FollowCamera, world Rover click, resizable simple Terminal, smooth replay, and Puzzle 1 flow verification. */
public final class PuzzleDesktopSmokeTest extends ApplicationAdapter {
    private HabitatScreen screen;
    private HabitatUi ui;
    private HabitatWorld world;
    private Viewport worldViewport;
    private InputProcessor input;
    private TextArea editor;
    private MarsWindow terminal, mission, output;
    private final java.util.Set<Integer> replayLines = new java.util.TreeSet<>();
    private int phase, assertions;
    private boolean checkedP4Intermediate;
    private long phaseStart;
    private static Throwable failure;
    private static final String REFERENCE = "harvest()\nmove('east')\nharvest()\nprint(get_pos())";

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Mars - Python puzzle desktop check");
        config.setWindowedMode(1280, 720);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new PuzzleDesktopSmokeTest(), config);
        if (failure != null) throw new AssertionError("Puzzle desktop smoke failed", failure);
    }

    @Override
    public void create() {
        screen = new HabitatScreen();
        screen.show();
        screen.resize(1280, 720);
        ui = field(screen, "ui", HabitatUi.class);
        world = field(screen, "world", HabitatWorld.class);
        worldViewport = field(screen, "viewport", Viewport.class);
        input = Gdx.input.getInputProcessor();
        editor = ui.stage().getRoot().findActor("puzzleEditor");
        terminal = field(ui, "terminal", MarsWindow.class);
        phaseStart = System.nanoTime();
    }

    @Override
    public void render() {
        try {
            screen.render(Gdx.graphics.getDeltaTime());
            // P6-P9 and B2-B4 replay up to 111 actions over three scenarios at normal animation speed.
            if ((System.nanoTime() - phaseStart) / 1e9 > (phase >= 18 ? 150 : 30)) {
                throw new AssertionError("phase timed out: " + phase + " " + screen.puzzleView());
            }
            switch (phase) {
                case 0 -> {
                    // 1. Mission Map BEFORE success + Telemetry Panel inspection + Camera/Exploration to Bio-Dome
                    press(Keys.M);
                    screen.render(0);
                    Label p1Status = field(ui, "p1MissionStatusLabel", Label.class);
                    check(p1Status.getText().toString().contains("TERSEDIA"), "mission map shows P1 TERSEDIA before success");
                    check(field(ui, "backendUsernameField", com.badlogic.gdx.scenes.scene2d.ui.TextField.class).getStyle().background != null,
                        "account fields keep their frame");
                    checkMissionMapFits("1280x720");
                    capture("p1-mission-before");
                    int rw0 = Gdx.graphics.getWidth(), rh0 = Gdx.graphics.getHeight();
                    ui.resize(900, 600); screen.render(0);
                    checkMissionMapFits("900x600");
                    capture("mission-map-900x600");
                    ui.resize(640, 480); screen.render(0);
                    checkMissionMapFits("640x480");
                    capture("mission-map-640x480");
                    ui.resize(rw0, rh0); screen.render(0);
                    press(Keys.ESCAPE);
                    screen.render(0);

                    walkSteps(Keys.D, 0.95f);
                    walkSteps(Keys.W, 2.15f);
                    walkSteps(Keys.D, 0.55f);
                    frameSteps(0.3f);
                    press(Keys.E);
                    screen.render(0);
                    check(world.mode() == HabitatWorld.Mode.INSPECTION, "inspection opened");
                    capture("p1-inspection");
                    press(Keys.ESCAPE);
                    screen.render(0);
                    check(world.mode() == HabitatWorld.Mode.EXPLORING, "Esc closes inspection");

                    // Walk to Bio-Dome Conservatory on East sector (wide northern corridor y~745 -> south to 460)
                    walkSteps(Keys.D, 2.15f);
                    walkSteps(Keys.S, 1.55f);
                    frameSteps(0.75f); // camera settles smoothly framing Bio-Dome
                    check(world.nearbyFacility() == HabitatWorld.Facility.ROVER, "astronaut near Bio-Dome Rover bay");
                    capture("p1-biodome-explore");

                    // Verify simple default terminal has Log auto-collapsed until output/run exists, and opens via Rover click!
                    clickWorldRover(0, 0);
                    frameSteps(0.75f);
                    check(world.mode() == HabitatWorld.Mode.TERMINAL, "clicking Rover opens unified coding terminal");
                    check(ui.stage().getKeyboardFocus() == editor, "terminal focuses editor");
                    check(editor.getText().equals(com.marsreboot.runtime.PuzzleDefinition.ONE.starter())
                        && !editor.getText().contains("move("), "P1 starts with a partial example");
                    workspaceChecks();
                    editorChecks();
                    check(terminal.isResizable(), "terminal supports interactive resize");
                    check(terminal.getWidth() <= 460f && terminal.getHeight() <= 430f, "compact default terminal keeps world open");

                    assertions += PythonEditorDesktopChecks.run(editor, input);
                    editor.setText(REFERENCE);
                    click("runPuzzle");
                    editor.setText("# draf baru saat Run\n1/0");
                    next();
                }
                case 1 -> {
                    if (screen.puzzleView().status() != Status.SUCCESS) break;
                    // Let smooth rover glide, harvest beam, & spore burst finish cleanly before capture
                    frameSteps(0.35f);
                    check(screen.puzzleView().snapshot().harvestCount() == 2, "clicked Run executes captured Python");
                    check(output.isVisible(), "output window opens with the result");
                    check(((PythonCodeArea) editor).activeLine() == 0, "edited text never shows a replay line");
                    check(screen.puzzleView().snapshot().actionCount() == 3, "Java metrics visible");
                    check(screen.puzzleView().completed(), "progress after replay");
                    check(editor.getText().contains("draf baru"), "editing during run preserved");
                    Actor retryBtn = ui.stage().getRoot().findActor("retryPuzzle");
                    Actor returnBtn = ui.stage().getRoot().findActor("returnHabitatPuzzle");
                    check(retryBtn != null && retryBtn.isVisible(), "Coba lagi visible after replay success");
                    check(returnBtn != null && returnBtn.isVisible(), "Kembali visible after replay success");
                    capture("p1-success");

                    // Coba lagi performs Reset while preserving code & session completion
                    click("retryPuzzle");
                    screen.render(0);
                    check(screen.puzzleView().status() == Status.READY, "Coba lagi resets status to READY");
                    check(screen.puzzleView().snapshot().remainingTargets().size() == 2, "Coba lagi restores crop markers");
                    check(screen.puzzleView().completed(), "Coba lagi preserves session completion");
                    check(editor.getText().contains("draf baru"), "Coba lagi preserves editor code");

                    editor.setText("while True: pass");
                    click("runPuzzle");
                    next();
                }
                case 2 -> {
                    if (screen.puzzleView().status() != Status.RUNNING) break;
                    click("stopPuzzle");
                    check(screen.puzzleView().status() == Status.STOPPED, "clicked Stop works");
                    check(editor.getText().equals("while True: pass"), "Stop preserves source");
                    next();
                }
                case 3 -> {
                    if (!screen.puzzleView().canRun()) break;
                    editor.setText("1/0");
                    click("runPuzzle");
                    next();
                }
                case 4 -> {
                    if (screen.puzzleView().status() != Status.ERROR) break;
                    check(screen.puzzleView().message().contains("ZeroDivisionError"), "real error displayed");
                    check(screen.puzzleView().completed(), "error after pass preserves session completion");
                    capture("p1-error");

                    // Mission Map after failed retry retains SELESAI
                    press(Keys.ESCAPE);
                    screen.render(0);
                    press(Keys.M);
                    screen.render(0);
                    Label p1Status = field(ui, "p1MissionStatusLabel", Label.class);
                    check(p1Status.getText().toString().contains("SELESAI"), "mission map keeps P1 SELESAI after failed retry");
                    capture("p1-mission-after");
                    press(Keys.ESCAPE);
                    screen.render(0);

                    // Settings Preview Visual toggle
                    press(Keys.O);
                    screen.render(0);
                    click("previewVisualBtn");
                    screen.render(0);
                    check(HabitatUi.isOutpostRestored(), "settings preview toggle works");
                    capture("p1-settings-preview");
                    click("previewVisualBtn");
                    screen.render(0);
                    check(!HabitatUi.isOutpostRestored(), "settings preview toggle resets");
                    press(Keys.ESCAPE);
                    screen.render(0);

                    // Reopen by pressing E near Bio-Dome, test resize drag + long code/output + [?] API drawer
                    press(Keys.E);
                    screen.render(0);
                    float w0 = terminal.getWidth();
                    Vector2 cStart = ui.stage().stageToScreenCoordinates(new Vector2(terminal.getRight() - 4f, terminal.getY() + 4f));
                    Vector2 cEnd = ui.stage().stageToScreenCoordinates(new Vector2(terminal.getRight() + 90f, Math.max(46f, terminal.getY() - 32f)));
                    input.touchDown(Math.round(cStart.x), Math.round(cStart.y), 0, Buttons.LEFT);
                    input.touchDragged(Math.round(cEnd.x), Math.round(cEnd.y), 0);
                    input.touchUp(Math.round(cEnd.x), Math.round(cEnd.y), 0, Buttons.LEFT);
                    screen.render(0);
                    check(terminal.getWidth() > w0 + 40f, "interactive corner resize expands terminal cleanly");

                    StringBuilder longCode = new StringBuilder();
                    for (int i = 1; i <= 26; i++) {
                        longCode.append("# baris komentar panjang ke-").append(i).append('\n');
                    }
                    longCode.append("for i in range(25):\n    print('baris output ke', i)\nharvest()\n");
                    editor.setText(longCode.toString());
                    editor.setCursorPosition(editor.getText().length());
                    click("runPuzzle");
                    next();
                }
                case 5 -> {
                    if (screen.puzzleView().status() != Status.INCOMPLETE) break;
                    Actor runBtn = ui.stage().getRoot().findActor("runPuzzle");
                    Vector2 runStage = runBtn.localToStageCoordinates(new Vector2(0f, 0f));
                    check(runBtn.isVisible() && runStage.y >= terminal.getTop() - MarsWindow.TITLE_HEIGHT
                        && runStage.y + runBtn.getHeight() <= terminal.getTop(),
                        "run controls stay in the title bar with long code and output");
                    capture("p1-long-code-output");

                    // Closed output stays closed until the next Run; the code window returns to its default place.
                    terminal.setSize(372f, 250f);
                    terminal.setPosition(14f, ui.stage().getViewport().getWorldHeight() - 298f);
                    screen.render(0);
                    click("closeOutput");
                    frameSteps(0.2f);
                    check(!output.isVisible(), "player can close the output window");
                    click("resetPuzzle");
                    frameSteps(0.1f);
                    check(!output.isVisible(), "Reset does not reopen a closed output window");
                    capture("p1-reset-after-pass");

                    editor.setText("import time\ntime.sleep(.35)\n" + REFERENCE);
                    click("runPuzzle");
                    press(Keys.ESCAPE);
                    screen.render(0);
                    next();
                }
                case 6 -> {
                    if (screen.puzzleView().status() != Status.SUCCESS) break;
                    check(ui.stage().getKeyboardFocus() == null, "Esc releases focus while Run continues");
                    press(Keys.E);
                    frameSteps(0.5f);
                    check(ui.stage().getKeyboardFocus() == editor, "reopen restores editor focus");
                    check(editor.getText().contains("time.sleep"), "Esc/reopen preserves draft");
                    next();
                    Gdx.graphics.setWindowedMode(1440, 900);
                }
                case 7 -> {
                    frameSteps(0.15f);
                    capture("p1-1440x900");
                    next();
                    Gdx.graphics.setWindowedMode(900, 600);
                }
                case 8 -> {
                    frameSteps(0.15f);
                    capture("p1-900x600");
                    next();
                    Gdx.graphics.setWindowedMode(640, 480);
                }
                case 9 -> {
                    frameSteps(0.15f);
                    capture("p1-640x480");
                    check(ui.stage().getKeyboardFocus() == editor, "resize keeps focus");
                    float stageW = ui.stage().getWidth(), stageH = ui.stage().getHeight();
                    float rightGap = stageW - mission.getRight(), topGap = stageH - mission.getTop(), codeX = terminal.getX();
                    int realW = Gdx.graphics.getWidth(), realH = Gdx.graphics.getHeight();
                    ui.resize(1600, 800); screen.render(0);
                    check(Math.abs(ui.stage().getWidth() - mission.getRight() - rightGap) < 1f
                        && Math.abs(ui.stage().getHeight() - mission.getTop() - topGap) < 1f,
                        "mission keeps its distance from the top right corner after resizing");
                    check(Math.abs(terminal.getX() - codeX) < 1f, "code keeps its distance from the left edge after resizing");
                    ui.resize(realW, realH); screen.render(0);
                    click("returnHabitatPuzzle");
                    screen.render(0);
                    check(world.mode() == HabitatWorld.Mode.EXPLORING, "Kembali returns cleanly to exploring");
                    press(Keys.E); screen.render(0); next();
                }
                case 10 -> {
                    click("selectPuzzle2"); screen.render(0);
                    check(screen.puzzleView().puzzle().number() == 2, "P2 selection unlocked after P1");
                    check(screen.puzzleView().snapshot().remainingTargets().size() == 4, "P2 displays four targets");
                    PythonEditorDesktopChecks.typeLoopReference(editor, input); assertions++;
                    click("runPuzzle"); next();
                }
                case 11 -> {
                    if (screen.puzzleView().status() != Status.SUCCESS) break;
                    check(screen.puzzleView().snapshot().harvestCount() == 4, "P2 four harvests visible");
                    check(screen.puzzleView().snapshot().actionCount() == 7, "P2 seven actions");
                    HabitatRenderer renderer = field(screen, "renderer", HabitatRenderer.class);
                    float beamToX = field(renderer, "beamToX", Float.class);
                    float expectedLastPodX = HabitatWorld.hydroCellBox(3, 0, 4).centerX();
                    check(Math.abs(beamToX - expectedLastPodX) < 1f && beamToX <= HabitatWorld.GARDEN.right(),
                        "P2 harvest beam targets 4-column pod x=3 (" + expectedLastPodX + "), got " + beamToX);
                    check(field(ui,"successSummaryLabel",Label.class).getText().toString().contains("4 dipanen"), "P2 success summary is dynamic");
                    capture("p2-success");
                    String p2Draft = editor.getText();
                    click("selectPuzzle1"); screen.render(0);
                    check(screen.puzzleView().puzzle().number() == 1 && screen.puzzleView().completed(), "P1 completion preserved");
                    check(editor.getText().contains("time.sleep"), "P1 draft restored");
                    click("selectPuzzle2"); screen.render(0);
                    check(editor.getText().equals(p2Draft) && screen.puzzleView().completed(), "P2 draft and completion restored");
                    click("selectPuzzle3"); screen.render(0);
                    check(screen.puzzleView().puzzle().number()==3,"P3 unlock and selector");
                    check(screen.puzzleView().snapshot().remainingTargets().size()==2,"P3 only two ripe targets");
                    editor.setText(com.marsreboot.runtime.PuzzleDefinition.TWO.reference());click("runPuzzle");next();
                }
                case 12 -> {
                    if(screen.puzzleView().status()!=Status.INCOMPLETE)break;
                    check(!screen.puzzleView().completed() && screen.puzzleView().snapshot().invalidHarvestCount()==2,"young attempt fails without progress");
                    check(field(ui,"consoleTitleLabel",Label.class).getText().toString().contains("muda"),"young violation has specific result title");
                    capture("p3-young-violation");
                    editor.setText(com.marsreboot.runtime.PuzzleDefinition.THREE.reference());click("runPuzzle");next();
                }
                case 13 -> {
                    if(screen.puzzleView().status()!=Status.SUCCESS)break;
                    check(screen.puzzleView().snapshot().actionCount()==5,"sensor solution costs five actions");
                    check(screen.puzzleView().snapshot().harvestCount()==2,"P3 ripe harvest count");
                    check(field(ui,"successSummaryLabel",Label.class).getText().toString().contains("2 dipanen"),"P3 two target summary");
                    capture("p3-success");
                    String p3Draft=editor.getText();click("selectPuzzle2");screen.render(0);
                    check(screen.puzzleView().completed(),"P2 completion survives P3");
                    click("selectPuzzle3");screen.render(0);
                    check(screen.puzzleView().completed() && editor.getText().equals(p3Draft),"P3 draft/completion survive switching");
                    click("selectPuzzle4");screen.render(0);
                    check(screen.puzzleView().puzzle().number()==4 && screen.puzzleView().scenarioCount()==2,"P4 unlocked, two cases");
                    check(screen.puzzleView().snapshot().waterRemaining()==2,"P4 starts with two water");
                    capture("p4-dry-start");
                    editor.setText("water()\nmove('east')\nmove('east')\nwater()\nmove('east')");
                    click("runPuzzle");next();
                }
                case 14 -> {
                    if(screen.puzzleView().status()!=Status.INCOMPLETE)break;
                    check(!screen.puzzleView().completed() && screen.puzzleView().scenariosPassed()==1,"hardcode does not pass P4");
                    check(screen.puzzleView().scenarioId().equals("p4-b"),"second case failure displayed");
                    capture("p4-hardcode-failure");click("resetPuzzle");screen.render(0);
                    check(screen.puzzleView().scenarioNumber()==1 && screen.puzzleView().snapshot().waterRemaining()==2,"P4 reset fixture/water");
                    editor.setText(com.marsreboot.runtime.PuzzleDefinition.FOUR.reference());click("runPuzzle");next();
                }
                case 15 -> {
                    int shownLine = ((PythonCodeArea) editor).activeLine();
                    if (shownLine > 0 && replayLines.add(shownLine)) capture("p4-replay-line-" + shownLine);
                    if(screen.puzzleView().status()==Status.REPLAYING && screen.puzzleView().scenarioNumber()==2 && !checkedP4Intermediate) {
                        check(!screen.puzzleView().completed() && screen.puzzleView().scenariosPassed()==1,"first scenario replay never grants completion");
                        checkedP4Intermediate=true;
                    }
                    if(screen.puzzleView().status()!=Status.SUCCESS)break;
                    check(checkedP4Intermediate,"second scenario replay observed");
                    check(replayLines.equals(java.util.Set.of(2,3,5)),"replay highlights sensor and action lines: "+replayLines);
                    frameSteps(0.5f);
                    check(((PythonCodeArea) editor).activeLine()==0,"last highlighted line clears after the replay");
                    check(screen.puzzleView().completed() && screen.puzzleView().scenariosPassed()==2,"P4 all scenarios pass");
                    check(screen.puzzleView().totalActions()==10 && screen.puzzleView().totalWaterUsed()==4,"P4 totals shown");
                    check(screen.puzzleView().snapshot().dryCells().isEmpty(),"all required cells moist");
                    check(field(ui,"successSummaryLabel",Label.class).getText().toString().contains("10 aksi"),"P4 success summary");
                    capture("p4-success");click("selectPuzzle3");screen.render(0);
                    check(screen.puzzleView().completed() && editor.getText().contains("can_harvest"),"P3 draft/progress preserved after P4");
                    click("selectPuzzle4");screen.render(0);
                    check(screen.puzzleView().completed() && editor.getText().contains("needs_water"),"P4 draft/progress preserved");
                    click("selectPuzzle5");screen.render(0);
                    check(screen.puzzleView().puzzle().number()==5 && screen.puzzleView().scenarioCount()==3,"P5 unlocked, three cases");
                    check(terminal.getTitleLabel().getText().toString().equals("p5.py"),"code window names the active puzzle file");
                    capture("p5-start");
                    editor.setText(com.marsreboot.runtime.PuzzleDefinition.FIVE.reference());click("runPuzzle");next();
                }
                case 16 -> {
                    if(screen.puzzleView().status()!=Status.SUCCESS)break;
                    check(screen.puzzleView().completed() && screen.puzzleView().scenariosPassed()==3,"P5 all scenarios pass");
                    check(screen.puzzleView().totalActions()==15 && screen.puzzleView().totalWaterUsed()==6,"P5 totals shown");
                    capture("p5-success");

                    // Bug 4b check: API call limit with 0 actions shows API limit message, not action limit.
                    editor.setText("for i in range(1100):\n    needs_water()");
                    click("runPuzzle");
                    next();
                }
                case 17 -> {
                    if (screen.puzzleView().status() != Status.LIMIT_EXCEEDED) break;
                    String limitTitle = field(ui, "consoleTitleLabel", Label.class).getText().toString();
                    check(limitTitle.contains("API") && !limitTitle.contains("aksi"),
                        "API limit shows API message instead of action limit: " + limitTitle);
                    startBonus(com.marsreboot.runtime.PuzzleDefinition.SIX);
                }
                case 18 -> {
                    if (finishBonus(com.marsreboot.runtime.PuzzleDefinition.SIX, 78)) startBonus(com.marsreboot.runtime.PuzzleDefinition.SEVEN);
                }
                case 19 -> {
                    if (finishBonus(com.marsreboot.runtime.PuzzleDefinition.SEVEN, 58)) startBonus(com.marsreboot.runtime.PuzzleDefinition.EIGHT);
                }
                case 20 -> {
                    if (finishBonus(com.marsreboot.runtime.PuzzleDefinition.EIGHT, 92)) startBonus(com.marsreboot.runtime.PuzzleDefinition.NINE);
                }
                case 21 -> {
                    if (!finishBonus(com.marsreboot.runtime.PuzzleDefinition.NINE, 32)) break;
                    // Select B1 root puzzle (unlocked after P6).
                    click("selectPuzzleB1");
                    screen.render(0);
                    check(screen.puzzleView().puzzle() == com.marsreboot.runtime.PuzzleDefinition.B1, "B1 unlocked after P6");
                    check(terminal.getTitleLabel().getText().toString().equals("b1.py"), "B1 code window named b1.py");
                    check(field(ui, "logHeaderLabel", Label.class).getText().toString().contains("B1")
                        && !field(ui, "logHeaderLabel", Label.class).getText().toString().contains("/ 9"),
                        "B1 field log header does not use PUZZLE n / 9");
                    // Check all 6 puzzle tabs fit at minimum missionWindow width (270).
                    float oldMw = mission.getWidth();
                    mission.setWidth(270f);
                    mission.validate();
                    Actor b1Tab = ui.stage().getRoot().findActor("selectPuzzleB1");
                    Vector2 b1Right = b1Tab.localToStageCoordinates(new Vector2(b1Tab.getWidth(), 0f));
                    check(b1Right.x <= mission.getRight() + 1f, "all 6 tabs fit at min mission width");
                    mission.setWidth(oldMw);
                    mission.validate();
                    screen.render(0);
                    capture("b1-start");

                    // Close terminal, click Rover at B1 start (3,4) on 7x5 grid, and verify terminal reopens!
                    press(Keys.ESCAPE);
                    frameSteps(0.4f);
                    check(world.mode() == HabitatWorld.Mode.EXPLORING, "Esc closes terminal on B1");
                    clickWorldRover(3, 4, 7, 5);
                    frameSteps(0.4f);
                    check(world.mode() == HabitatWorld.Mode.TERMINAL, "clicking B1 Rover at (3,4) opens terminal");

                    editor.setText(com.marsreboot.runtime.PuzzleDefinition.B1.reference());
                    click("runPuzzle");
                    next();
                }
                case 22 -> {
                    if (screen.puzzleView().status() != Status.SUCCESS) break;
                    frameSteps(0.35f);
                    check(screen.puzzleView().completed() && screen.puzzleView().scenariosPassed() == 2, "B1 both scenarios pass");
                    check(screen.puzzleView().totalActions() == 50 && screen.puzzleView().totalWaterUsed() == 4, "B1 totals 50 actions / 4 water");
                    check(field(ui, "successSummaryLabel", Label.class).getText().toString().contains("50 aksi"), "B1 success summary");
                    capture("b1-success");
                    startBonus(com.marsreboot.runtime.PuzzleDefinition.B2);
                }
                case 23 -> {
                    if (finishBonus(com.marsreboot.runtime.PuzzleDefinition.B2, 72)) startBonus(com.marsreboot.runtime.PuzzleDefinition.B3);
                }
                case 24 -> {
                    if (finishBonus(com.marsreboot.runtime.PuzzleDefinition.B3, 111)) startBonus(com.marsreboot.runtime.PuzzleDefinition.B4);
                }
                case 25 -> {
                    if (!finishBonus(com.marsreboot.runtime.PuzzleDefinition.B4, 102)) break;
                    System.out.println("PASS: " + assertions + " Python puzzle desktop assertions; P1-P9, B1-B4, windows, editor, real CPython and OpenGL.");
                    Gdx.app.exit();
                }
            }
        } catch (Throwable error) {
            failure = error;
            error.printStackTrace();
            Gdx.app.exit();
        }
    }

    /** Selects a 3-scenario puzzle (P6-P9, B2-B4) unlocked by the previous one, checks its window and tab fit, and runs its reference. */
    private void startBonus(com.marsreboot.runtime.PuzzleDefinition puzzle) {
        String name = puzzle.code().toLowerCase(java.util.Locale.ROOT);
        String tabName = "selectPuzzle" + (puzzle.isBonus() ? puzzle.code() : String.valueOf(puzzle.number()));
        click(tabName);
        screen.render(0);
        check(screen.puzzleView().puzzle() == puzzle, puzzle + " unlocked after " + puzzle.prerequisite());
        check(screen.puzzleView().scenarioCount() == 3, puzzle + " has three scenarios");
        check(terminal.getTitleLabel().getText().toString().equals(name + ".py"), puzzle + " code window named " + name + ".py");
        float oldMw = mission.getWidth();
        mission.setWidth(270f);
        mission.validate();
        Actor tab = ui.stage().getRoot().findActor(tabName);
        Vector2 right = tab.localToStageCoordinates(new Vector2(tab.getWidth(), 0f));
        check(right.x <= mission.getRight() + 1f, puzzle + " tab fits at min mission width");
        mission.setWidth(oldMw);
        mission.validate();
        screen.render(0);
        capture(name + "-start");
        editor.setText(puzzle.reference());
        click("runPuzzle");
        next();
    }

    private boolean finishBonus(com.marsreboot.runtime.PuzzleDefinition puzzle, int actions) {
        if (screen.puzzleView().status() != Status.SUCCESS) return false;
        frameSteps(0.35f);
        check(screen.puzzleView().completed() && screen.puzzleView().scenariosPassed() == 3, puzzle + " all scenarios pass");
        int water = puzzle.watering() ? 9 : 0;
        check(screen.puzzleView().totalActions() == actions && screen.puzzleView().totalWaterUsed() == water,
            puzzle + " totals " + actions + " actions / " + water + " water");
        check(field(ui, "successSummaryLabel", Label.class).getText().toString().contains(actions + " aksi"), puzzle + " success summary");
        capture(puzzle.code().toLowerCase(java.util.Locale.ROOT) + "-success");
        return true;
    }

    private void workspaceChecks() {
        mission = field(ui, "missionWindow", MarsWindow.class);
        output = field(ui, "outputWindow", MarsWindow.class);
        check(mission.isVisible() && !output.isVisible(), "code and mission open first; output waits for a result");
        check(terminal.getRight() < mission.getX(), "default windows leave the middle free");
        capture("p1-workspace");

        float top = mission.getTop(), height = mission.getHeight();
        click("minimizeMission"); screen.render(0);
        check(mission.isMinimized() && mission.getHeight() == MarsWindow.TITLE_HEIGHT, "mission minimizes to its title");
        check(Math.abs(mission.getTop() - top) < 1f, "minimizing keeps the title bar in place");
        capture("p1-mission-minimized");
        click("minimizeMission"); screen.render(0);
        check(!mission.isMinimized() && Math.abs(mission.getHeight() - height) < 1f, "mission restores its size");

        click("closeMission"); screen.render(0);
        check(!mission.isVisible(), "mission closes");
        click("dockMission"); screen.render(0);
        check(mission.isVisible(), "dock reopens mission");

        click("minimizeCode"); screen.render(0);
        String hiddenCode = editor.getText();
        input.keyTyped('z'); screen.render(0);
        check(terminal.isMinimized() && editor.getText().equals(hiddenCode), "typing never reaches a minimized editor");
        click("dockCode"); screen.render(0);
        check(!terminal.isMinimized() && ui.stage().getKeyboardFocus() == editor, "dock restores code and focus");

        float missionX = mission.getX();
        drag(mission.getX() + 60f, mission.getTop() - 16f, -70f, -20f);
        frameSteps(0.1f);
        check(mission.getX() < missionX - 50f, "mission moves freely and stays where it was dropped");
        drag(mission.getX() + 60f, mission.getTop() - 16f, 70f, 20f);
        screen.render(0);

        // Wheel over a panel scrolls that panel; the map zoom must not change.
        FollowCamera camera = field(screen, "followCamera", FollowCamera.class);
        float zoom = camera.zoom();
        for (int i = 0; i < 3; i++) click("nextHint");
        screen.render(0);
        ScrollPane scroll = ui.stage().getRoot().findActor("missionScroll");
        float before = scroll.getScrollY();
        hover(scroll);
        input.scrolled(0f, 2f);
        frameSteps(0.5f);
        check(scroll.getScrollY() > before, "wheel scrolls mission text");
        check(camera.zoom() == zoom, "wheel over a panel leaves the map zoom alone");
        scroll.setScrollY(0f);
    }

    private void editorChecks() {
        PythonCodeArea code = (PythonCodeArea) editor;
        String original = code.getText();
        code.setText("x = 1\n# " + "kata ".repeat(14) + "\nharvest()\n");
        code.setCursorPosition(0);
        code.setSelection(0, 0);
        screen.render(0);
        var rows = code.visibleRows();
        check(rows.stream().filter(r -> r.sourceLine() == 2).count() > 1, "long line wraps into several rows");
        check(rows.stream().filter(r -> r.sourceLine() == 2 && r.first()).count() == 1, "wrapped line is numbered once");
        check(rows.stream().anyMatch(r -> r.sourceLine() == 3 && r.first()), "line after a wrapped line keeps its source number: " + rows);
        check(rows.get(rows.size() - 1).sourceLine() == 4, "empty last line is numbered");
        float lineHeight = code.getStyle().font.getLineHeight();
        for (int i = 1; i < rows.size(); i++) {
            check(Math.abs(rows.get(i - 1).y() - rows.get(i).y() - lineHeight) < 0.01f, "each row is drawn one line lower: " + rows);
        }
        capture("editor-wrapped-colors");

        code.setText("");
        screen.render(0);
        check(code.visibleRows().size() == 1 && code.visibleRows().get(0).sourceLine() == 1, "empty editor shows line 1");

        code.setText("harvest()\n".repeat(60));
        code.setCursorPosition(3);
        code.setSelection(3, 3);
        screen.render(0);
        code.setActiveLine(50);
        check(code.visibleRows().stream().anyMatch(r -> r.sourceLine() == 50), "replay scrolls to an off-screen line");
        check(code.getText().equals("harvest()\n".repeat(60)), "following the replay never edits the code");
        capture("editor-follow-line");
        code.setActiveLine(0);
        check(code.getCursorPosition() == 3, "caret returns after the replay");
        code.setActiveLine(50);
        code.setCursorPosition(20);
        code.setActiveLine(0);
        check(code.getCursorPosition() == 20, "a caret moved by the player is kept");
        code.setSelection(0, 9);
        code.setActiveLine(1); code.setActiveLine(55);
        check(code.getSelection().equals("harvest()"), "following never discards a selection");
        code.setActiveLine(0);
        code.clearSelection();
        code.setText(original);
        ui.stage().setKeyboardFocus(code);
    }

    private void hover(Actor actor) {
        Vector2 point = actor.localToStageCoordinates(new Vector2(actor.getWidth() / 2, actor.getHeight() / 2));
        ui.stage().stageToScreenCoordinates(point);
        input.mouseMoved(Math.round(point.x), Math.round(point.y));
    }

    private void drag(float stageX, float stageY, float dx, float dy) {
        Vector2 from = ui.stage().stageToScreenCoordinates(new Vector2(stageX, stageY));
        Vector2 to = ui.stage().stageToScreenCoordinates(new Vector2(stageX + dx, stageY + dy));
        input.touchDown(Math.round(from.x), Math.round(from.y), 0, Buttons.LEFT);
        input.touchDragged(Math.round(to.x), Math.round(to.y), 0);
        input.touchUp(Math.round(to.x), Math.round(to.y), 0, Buttons.LEFT);
    }

    private void checkMissionMapFits(String sizeLabel) {
        com.badlogic.gdx.scenes.scene2d.ui.Window mapWin = field(ui, "missionMapWindow", com.badlogic.gdx.scenes.scene2d.ui.Window.class);
        Actor closeBtn = ui.stage().getRoot().findActor("closeMissionMap");
        check(closeBtn != null && closeBtn.isVisible(), "closeMissionMap visible at " + sizeLabel);
        float sw = ui.stage().getViewport().getWorldWidth(), sh = ui.stage().getViewport().getWorldHeight();
        check(mapWin.getY() >= 0f && mapWin.getTop() <= sh + 1f && mapWin.getX() >= 0f && mapWin.getRight() <= sw + 1f,
            "missionMapWindow fits inside stage at " + sizeLabel + ": y=" + mapWin.getY() + " top=" + mapWin.getTop() + " sh=" + sh);
        Vector2 closePos = closeBtn.localToStageCoordinates(new Vector2(0f, 0f));
        check(closePos.y >= 0f && closePos.y + closeBtn.getHeight() <= sh + 1f,
            "closeMissionMap button stays on-screen at " + sizeLabel);
    }

    private void clickWorldRover(int cellX, int cellY) {
        clickWorldRover(cellX, cellY, 2, 1);
    }

    private void clickWorldRover(int cellX, int cellY, int cols, int rows) {
        HabitatWorld.Box box = HabitatWorld.roverBayBox(cellX, cellY, cols, rows);
        Vector3 proj = worldViewport.project(new Vector3(box.centerX(), box.centerY(), 0f));
        int sx = Math.round(proj.x);
        int sy = Gdx.graphics.getHeight() - Math.round(proj.y);
        input.touchDown(sx, sy, 0, Buttons.LEFT);
        input.touchUp(sx, sy, 0, Buttons.LEFT);
    }

    private void click(String name) {
        Actor button = ui.stage().getRoot().findActor(name);
        check(button != null, "missing actor: " + name);
        Vector2 point = button.localToStageCoordinates(new Vector2(button.getWidth() / 2, button.getHeight() / 2));
        ui.stage().stageToScreenCoordinates(point);
        input.touchDown(Math.round(point.x), Math.round(point.y), 0, Buttons.LEFT);
        input.touchUp(Math.round(point.x), Math.round(point.y), 0, Buttons.LEFT);
    }

    private void next() { phase++; phaseStart = System.nanoTime(); }
    private void press(int key) { input.keyDown(key); input.keyUp(key); }

    private void walkSteps(int key, float seconds) {
        input.keyDown(key);
        frameSteps(seconds);
        input.keyUp(key);
    }

    private void frameSteps(float seconds) {
        float step = 1f / 60f;
        int count = Math.max(1, Math.round(seconds / step));
        for (int i = 0; i < count; i++) {
            screen.render(step);
        }
    }

    private void capture(String name) {
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try {
            PixmapIO.writePNG(Gdx.files.absolute(System.getProperty("mars.reportDir", "../lwjgl3/build/reports/puzzle") + "/" + name + ".png"), image, -1, true);
        } finally {
            image.dispose();
        }
    }

    private void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        assertions++;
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

    @Override public void resize(int width, int height) { if (screen != null) screen.resize(width, height); }
    @Override public void dispose() { if (screen != null) screen.dispose(); }
}
