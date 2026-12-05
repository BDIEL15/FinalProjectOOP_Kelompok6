package com.marsreboot.habitat;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane.ScrollPaneStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextArea;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.ui.Window.WindowStyle;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.marsreboot.ExitConfirmationDialog;
import com.marsreboot.runtime.RunCoordinator;
import com.marsreboot.runtime.PuzzleDefinition;
import com.marsreboot.runtime.RunCoordinator.Status;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Rounded, non-boxy Mars Outpost HUD & Unified Resizable Rover Terminal:
 * - ExtendViewport(960, 600) with floating pill HUDs (no rigid edge-to-edge black bars)
 * - 3x supersampled anti-aliased rounded glass windows, pills, and buttons
 * - Minimalist movable & resizable Rover Terminal opened via direct Rover click or [E] nearby
 *   with expandable [?] API drawer and auto-collapsing [Log] output panel
 */
public final class HabitatUi implements Disposable {
    private static final Color COL_TEXT_PRIMARY = Color.valueOf("F8FAFC");
    private static final Color COL_TEXT_SECONDARY = Color.valueOf("CBD5E1");
    private static final Color COL_TEXT_MUTED = Color.valueOf("94A3B8");
    private static final Color COL_CYAN = Color.valueOf("38BDF8");
    private static final Color COL_AMBER = Color.valueOf("F59E0B");
    private static final Color COL_EMERALD = Color.valueOf("34D399");
    private static final Color COL_CORAL = Color.valueOf("F87171");

    public static final float TERMINAL_MIN_W = 350f;
    public static final float TERMINAL_MIN_H = 280f;

    private static boolean outpostRestored = false;
    private static boolean reducedMotion = false;
    private static boolean highContrastFocus = true;

    public static boolean isOutpostRestored() { return outpostRestored; }
    public static boolean isReducedMotion() { return reducedMotion; }
    public static boolean isHighContrastFocus() { return highContrastFocus; }
    public static void setOutpostRestored(boolean restored) { outpostRestored = restored; saveSettings(); }
    public static void setReducedMotion(boolean enabled) { reducedMotion = enabled; saveSettings(); }
    public static void setHighContrastFocus(boolean enabled) { highContrastFocus = enabled; saveSettings(); }

    public static void loadSettings() {
        Preferences saved = Gdx.app.getPreferences("mars-reboot-settings");
        outpostRestored = saved.getBoolean("outpostRestored", false);
        reducedMotion = saved.getBoolean("reducedMotion", false);
        highContrastFocus = saved.getBoolean("highContrastFocus", true);
    }

    private static void saveSettings() {
        if (Gdx.app == null) return;
        Preferences saved = Gdx.app.getPreferences("mars-reboot-settings");
        saved.putBoolean("outpostRestored", outpostRestored);
        saved.putBoolean("reducedMotion", reducedMotion);
        saved.putBoolean("highContrastFocus", highContrastFocus);
        saved.flush();
    }

    public enum AuxOverlay { NONE, FIELD_LOG, MISSION_MAP, SETTINGS }

    private final HabitatWorld world;
    private final RunCoordinator coordinator;
<<<<<<< Updated upstream
    private TextButton puzzleOneButton, puzzleTwoButton, puzzleThreeButton, puzzleFourButton, puzzleFiveButton;
    private Label p2MissionStatusLabel, p3MissionStatusLabel, p4MissionStatusLabel, p5MissionStatusLabel, puzzleHintLabel;
=======
    private TextButton puzzleOneButton, puzzleTwoButton, puzzleThreeButton, puzzleFourButton, puzzleFiveButton, puzzleSixButton, puzzleSevenButton, puzzleEightButton, puzzleNineButton, puzzleB1Button;
    private Label p2MissionStatusLabel, p3MissionStatusLabel, p4MissionStatusLabel, p5MissionStatusLabel, p6MissionStatusLabel, p7MissionStatusLabel, p8MissionStatusLabel, p9MissionStatusLabel, b1MissionStatusLabel, puzzleHintLabel;
>>>>>>> Stashed changes
    private final java.util.Map<PuzzleDefinition,String> drafts = new java.util.EnumMap<>(PuzzleDefinition.class);
    private final Stage stage = new Stage(new ExtendViewport(960f, 600f));
    private final Skin skin = new Skin(Gdx.files.internal("ui/uiskin.json"));
    private final List<Texture> ownedTextures = new ArrayList<>();
    private final List<BitmapFont> ownedFonts = new ArrayList<>();

    private final BitmapFont uiFont;
    private final BitmapFont uiBoldFont;
    private final BitmapFont monoFont;
    private final BitmapFont hudFont;
    private final BitmapFont hudBoldFont;

    private final Label prompt;
    private final Label modeBadge;
    private final Label puzzleStats;
    private final Label goalSummaryLabel;
    private final Label goalStatusLabel;
    private final Label editorHeaderRangeLabel;
    private final Label lineNumbersLabel;
    private Label logHeaderLabel;
    private final Label[] logNoteLabels = new Label[3];
    private TextButton nextHintBtn;
    private PuzzleDefinition helpPuzzle;
    private int helpTier;
    private int errorLine;
    private String errorSource;
    private final Label consoleTitleLabel;
    private final Label consoleDetailLabel;
    private final ScrollPane consoleScroll;
    private final Table consoleBox;
    private final Cell<Table> consoleBoxCell;
    private final Table editorPanel;
    private final Table bottomPromptBox;
    private final Table successSummaryRow;
    private final Cell<Table> successSummaryRowCell;
    private final Label successSummaryLabel;

    private final Drawable promptIdleBg;
    private final Drawable promptNearBg;
    private final Drawable promptModalBg;
    private final Drawable consoleNormalBg;
    private final Drawable consoleSuccessBg;
    private final Drawable consoleErrorBg;
    private final Drawable consoleWarnBg;
    private final Drawable editorNormalBg;
    private final Drawable editorFocusHighBg;
    private final Drawable editorFocusStdBg;
    private final Drawable cardNeutralBg;
    private final Drawable cardCyanBg;
    private final Drawable cardEmeraldBg;
    private final Drawable cardAmberBg;

    private final TextFieldStyle editorStyle;
    private final TextButton reducedMotionBtn;
    private final TextButton soundBtn;
    private final TextButton highContrastBtn;
    private final TextButton previewVisualBtn;
    private final TextButton logToggleBtn;
    private final TextButton helpToggleBtn;

    private final Table p1MissionCard;
    private final Label p1MissionStatusLabel;
    private final Label p1MissionDetailLabel;
    private final TextField backendUsernameField;
    private final TextField backendPasswordField;
    private final Label backendStatusLabel;
    private final Label backendBestScoreLabel;
    private final Label backendLeaderboardLabel;
    private final TextButton backendLoginButton;
    private final TextButton backendRegisterButton;
    private final TextButton backendLogoutButton;
    private final TextButton saveScoreButton;
    private final Cell<TextButton> saveScoreButtonCell;
    private final LabelStyle cyanStyle;
    private final LabelStyle emeraldStyle;
    private final LabelStyle amberStyle;
    private final ScoreBackendClient scoreBackend;
    private PuzzleDefinition selectedScorePuzzle = PuzzleDefinition.ONE;

    // Reflection fields inspected by desktop smoke tests
    private final Window inspection;
    private final Window terminal;
    private final TextArea editor;

    private final Window helpDrawer;
    private final Window fieldLogWindow;
    private final Window missionMapWindow;
    private final Window settingsWindow;
    private final Table emoteMenu;
    private final Vector3 emoteWorldTmp = new Vector3();
    private final Vector2 emoteStageTmp = new Vector2();
    private final ExitConfirmationDialog exitDialog;

    private final TextButton runButton;
    private final TextButton stopButton;
    private final TextButton resetButton;
    private final TextButton retryButton;
    private final TextButton returnHabitatButton;

    private HabitatWorld.Mode shown;
    private AuxOverlay activeOverlay = AuxOverlay.NONE;
    private RunCoordinator.View shownPuzzle;
    private long scoreAttemptedGeneration = -1;
    private long scoreSavedGeneration = -1;
    private long scoreSubmissionGeneration = -1;
    private String scoreSubmissionId;
    private boolean helpDrawerOpen = false;
    private boolean logManualExpanded = false;

    public HabitatUi(HabitatWorld world, RunCoordinator coordinator) {
        this(world, coordinator, new ScoreBackendClient());
    }

    public HabitatUi(HabitatWorld world, RunCoordinator coordinator, ScoreBackendClient scoreBackend) {
        this.world = world;
        this.coordinator = coordinator;
        this.scoreBackend = scoreBackend;
        loadSettings();

        // Clear ~18 UI-unit body typography + 15 UI-unit top/bottom pills
        uiFont = loadBitmapFont("ui/ui_sans.fnt", "ui/ui_sans.png", 0.50f, false);
        uiBoldFont = loadBitmapFont("ui/ui_sans_bold.fnt", "ui/ui_sans_bold.png", 0.50f, false);
        monoFont = loadBitmapFont("ui/ui_mono.fnt", "ui/ui_mono.png", 0.53f, false);
        hudFont = loadBitmapFont("ui/ui_sans.fnt", "ui/ui_sans.png", 0.43f, false);
        hudBoldFont = loadBitmapFont("ui/ui_sans_bold.fnt", "ui/ui_sans_bold.png", 0.43f, false);

        LabelStyle bodyStyle = new LabelStyle(uiFont, COL_TEXT_PRIMARY);
        LabelStyle mutedStyle = new LabelStyle(uiFont, COL_TEXT_SECONDARY);
        LabelStyle boldStyle = new LabelStyle(uiBoldFont, COL_TEXT_PRIMARY);
        LabelStyle hudStyle = new LabelStyle(hudFont, COL_TEXT_PRIMARY);
        LabelStyle hudMutedStyle = new LabelStyle(hudFont, COL_TEXT_MUTED);
        LabelStyle hudBoldStyle = new LabelStyle(hudBoldFont, COL_TEXT_PRIMARY);
        LabelStyle monoStyle = new LabelStyle(monoFont, COL_TEXT_MUTED);

        cyanStyle = new LabelStyle(uiBoldFont, COL_CYAN);
        emeraldStyle = new LabelStyle(uiBoldFont, COL_EMERALD);
        amberStyle = new LabelStyle(uiBoldFont, COL_AMBER);
        LabelStyle consoleTitleStyle = new LabelStyle(uiBoldFont, COL_CYAN);

        Drawable topPillBg = makeRoundedBox(28, 12, Color.valueOf("091220E6"), Color.valueOf("334155"), 1.5f);
        Drawable statusPillBg = makeRoundedBox(26, 12, Color.valueOf("0C192CE6"), COL_CYAN, 1.5f);
        promptIdleBg = makeRoundedBox(28, 14, Color.valueOf("091220E0"), Color.valueOf("334155"), 1.5f);
        promptNearBg = makeRoundedBox(28, 14, Color.valueOf("071D2EEB"), COL_CYAN, 1.8f);
        promptModalBg = makeRoundedBox(28, 14, Color.valueOf("21150CEB"), COL_AMBER, 1.8f);

        cardNeutralBg = makeRoundedBox(26, 11, Color.valueOf("0E1828EB"), Color.valueOf("334155"), 1.5f);
        cardCyanBg = makeRoundedBox(26, 11, Color.valueOf("081C2EEB"), COL_CYAN, 1.6f);
        cardEmeraldBg = makeRoundedBox(26, 11, Color.valueOf("06221BE8"), COL_EMERALD, 1.6f);
        cardAmberBg = makeRoundedBox(26, 11, Color.valueOf("22170BE8"), COL_AMBER, 1.6f);

        editorNormalBg = makeRoundedBox(26, 10, Color.valueOf("070F1CF2"), Color.valueOf("283A52"), 1.5f);
        editorFocusStdBg = makeRoundedBox(26, 10, Color.valueOf("07101DF4"), COL_CYAN, 2.0f);
        editorFocusHighBg = makeRoundedBox(26, 10, Color.valueOf("091527F6"), Color.valueOf("7DD3FC"), 2.5f);

        consoleNormalBg = makeRoundedBox(26, 10, Color.valueOf("08121FED"), Color.valueOf("334155"), 1.5f);
        consoleSuccessBg = makeRoundedBox(26, 10, Color.valueOf("06211AEE"), COL_EMERALD, 1.8f);
        consoleErrorBg = makeRoundedBox(26, 10, Color.valueOf("220B10EE"), COL_CORAL, 1.8f);
        consoleWarnBg = makeRoundedBox(26, 10, Color.valueOf("211509EE"), COL_AMBER, 1.8f);

        WindowStyle glassWindowStyle = new WindowStyle(
            uiBoldFont, COL_TEXT_PRIMARY,
            makeRoundedWindow(Color.valueOf("09111FEB"), Color.valueOf("38BDF8"), 14, 34)
        );
        WindowStyle warmWindowStyle = new WindowStyle(
            uiBoldFont, COL_TEXT_PRIMARY,
            makeRoundedWindow(Color.valueOf("0B111CEB"), COL_AMBER, 14, 34)
        );
        TextButtonStyle exitButtonStyle = makeButtonStyle(
            uiBoldFont, COL_TEXT_PRIMARY,
            Color.valueOf("641B24"), Color.valueOf("991B1B"), Color.valueOf("450A0A"),
            COL_CORAL, Color.WHITE, 10
        );
        TextButtonStyle hudExitButtonStyle = makeButtonStyle(
            hudBoldFont, COL_TEXT_PRIMARY,
            Color.valueOf("641B24EC"), Color.valueOf("991B1BF4"), Color.valueOf("450A0AFF"),
            COL_CORAL, Color.WHITE, 11
        );

        TextButtonStyle hudPillBtnStyle = makeButtonStyle(
            hudBoldFont, COL_TEXT_PRIMARY,
            Color.valueOf("122036EC"), Color.valueOf("1B3352F4"), Color.valueOf("264972FF"),
            Color.valueOf("3B526E"), COL_CYAN, 11
        );
        TextButtonStyle softBtnStyle = makeButtonStyle(
            uiBoldFont, COL_TEXT_PRIMARY,
            Color.valueOf("16243AEF"), Color.valueOf("203759F5"), Color.valueOf("294B7AFF"),
            Color.valueOf("475569"), COL_CYAN, 10
        );
        TextButtonStyle primaryEmeraldStyle = makeButtonStyle(
            uiBoldFont, Color.valueOf("042219"),
            COL_EMERALD, Color.valueOf("6EE7B7"), Color.valueOf("10B981"),
            Color.valueOf("A7F3D0"), Color.WHITE, 10
        );
        TextButtonStyle primaryCyanStyle = makeButtonStyle(
            uiBoldFont, Color.valueOf("051B2C"),
            COL_CYAN, Color.valueOf("7DD3FC"), Color.valueOf("0284C7"),
            Color.valueOf("BAE6FD"), Color.WHITE, 10
        );
        TextButtonStyle stopAmberStyle = makeButtonStyle(
            uiBoldFont, Color.valueOf("FFFBEB"),
            Color.valueOf("B45309"), Color.valueOf("D97706"), Color.valueOf("92400E"),
            COL_AMBER, Color.WHITE, 10
        );

        Drawable cursorDrawable = makeSolidColor(Color.valueOf("38BDF8"), 2, 18);
        Drawable selectionDrawable = makeSolidColor(new Color(0.22f, 0.74f, 0.97f, 0.35f), 2, 18);
        editorStyle = new TextFieldStyle(
            monoFont, COL_TEXT_PRIMARY, cursorDrawable, selectionDrawable, editorFocusHighBg
        );
        editorStyle.fontColor = COL_TEXT_PRIMARY;
        editorStyle.focusedFontColor = COL_TEXT_PRIMARY;

        ScrollPaneStyle scrollStyle = new ScrollPaneStyle();
        scrollStyle.vScroll = makeSolidColor(new Color(0.18f, 0.25f, 0.36f, 0.45f), 5, 16);
        scrollStyle.vScrollKnob = makeRoundedBox(8, 4, COL_CYAN, COL_CYAN, 0.5f);

        // --- Floating HUD Pills (Top & Bottom; world remains breathable!) ---
        Table root = new Table();
        root.setFillParent(true);
        root.top().left();
        stage.addActor(root);

        Table topLeftPill = new Table();
        topLeftPill.setBackground(topPillBg);
        topLeftPill.pad(6f, 14f, 6f, 14f);
        Label brandLabel = new Label("MARS_REBOOT.PY", new LabelStyle(hudBoldFont, COL_CYAN));
        puzzleStats = new Label("M1-P1 | PANEN 0/2 | AKSI 0/6", hudBoldStyle);
        topLeftPill.add(brandLabel).padRight(10f);
        topLeftPill.add(puzzleStats);

        Table topRightBar = new Table();
        topRightBar.defaults().space(6f);
        TextButton missionBtn = new TextButton("[M] Misi", hudPillBtnStyle);
        missionBtn.addListener(onAction(null, () -> toggleAuxOverlay(AuxOverlay.MISSION_MAP)));
        TextButton logBtn = new TextButton("[J] Log", hudPillBtnStyle);
        logBtn.addListener(onAction(null, () -> toggleAuxOverlay(AuxOverlay.FIELD_LOG)));
        TextButton settingsBtn = new TextButton("[O] Setelan", hudPillBtnStyle);
        settingsBtn.addListener(onAction(null, () -> toggleAuxOverlay(AuxOverlay.SETTINGS)));
        TextButton exitBtn = new TextButton("Keluar", hudExitButtonStyle);
        exitBtn.addListener(onAction(this::showExitConfirmation));

        Table badgeBox = new Table();
        badgeBox.setBackground(statusPillBg);
        badgeBox.pad(5f, 12f, 5f, 12f);
        modeBadge = new Label("OUTPOST", new LabelStyle(hudBoldFont, COL_EMERALD));
        badgeBox.add(modeBadge);

        topRightBar.add(logBtn).height(28f);
        topRightBar.add(missionBtn).height(28f);
        topRightBar.add(settingsBtn).height(28f);
        topRightBar.add(badgeBox).height(28f);
        topRightBar.add(exitBtn).height(28f);

        Table topRow = new Table();
        topRow.pad(10f, 14f, 0f, 14f);
        topRow.add(topLeftPill).left().expandX();
        topRow.add(topRightBar).right();
        root.add(topRow).growX().row();
        root.add().expand().row();

        bottomPromptBox = new Table();
        bottomPromptBox.setBackground(promptIdleBg);
        bottomPromptBox.pad(7f, 18f, 7f, 18f);
        prompt = new Label("Jelajahi Outpost [WASD] • Klik Rover atau [E] saat dekat", hudStyle);
        bottomPromptBox.add(prompt);

        Table bottomRow = new Table();
        bottomRow.pad(0f, 14f, 10f, 14f);
        bottomRow.add(bottomPromptBox).center();
        root.add(bottomRow).growX();

        // --- 1. Panel Telemetri Inspection Modal ---
        inspection = createBaseWindow(" PANEL TELEMETRI BIO-DOME | P1", warmWindowStyle, 560f, 340f);
        inspection.setPosition(200f, 130f);

        Table inspectIntro = new Table();
        inspectIntro.setBackground(cardCyanBg);
        inspectIntro.pad(10f, 14f, 10f, 14f);
        inspectIntro.add(wrapLabel("Misi 1: Panen 2 tanaman matang di Bio-Dome Timur memakai Rover.", boldStyle))
            .growX().minWidth(0).left();
        inspection.add(inspectIntro).growX().minWidth(0).pad(4f, 10f, 8f, 10f).row();

        Table inspectBody = new Table();
        inspectBody.setBackground(cardNeutralBg);
        inspectBody.pad(12f, 14f, 12f, 14f);
        inspectBody.add(wrapLabel("• Lokasi Target: petak (0,0) dan (1,0) di dalam kubah Bio-Dome.", bodyStyle))
            .growX().minWidth(0).left().padBottom(6f).row();
        inspectBody.add(wrapLabel("• Cara Kerja: berjalan ke Bio-Dome Timur lalu klik langsung pada Rover untuk menulis kode Python. P1: 6 aksi; P2: 12 aksi setelah P1 selesai.", mutedStyle))
            .growX().minWidth(0).left();
        inspection.add(inspectBody).growX().minWidth(0).pad(0f, 10f, 10f, 10f).row();

        Table inspectBtns = new Table();
        TextButton inspectCloseBtn = new TextButton("Kembali ke Outpost [Esc]", primaryCyanStyle);
        inspectCloseBtn.addListener(onAction(null, world::closePanel));
        TextButton inspectGoRoverBtn = new TextButton("Buka Editor Rover", softBtnStyle);
        inspectGoRoverBtn.addListener(onAction(() -> {
            world.closePanel();
            world.openRoverTerminal();
        }));
        inspectBtns.add(inspectGoRoverBtn).height(34f).padRight(10f);
        inspectBtns.add(inspectCloseBtn).height(34f);
        inspection.add(inspectBtns).right().pad(2f, 10f, 10f, 10f);

        // --- 2. Unified Simple & Resizable Rover Terminal Window ---
        terminal = new Window(" ROVER BIO-DOME | PUZZLE 1", glassWindowStyle);
        terminal.setName("roverTerminal");
        terminal.setVisible(false);
        terminal.setMovable(true);
        terminal.setResizable(true);
        terminal.setResizeBorder(14);
        terminal.setSize(430f, 400f);
        terminal.setPosition(16f, 82f);
        terminal.setKeepWithinStage(false);
        terminal.pad(36f, 10f, 8f, 10f);

        helpToggleBtn = new TextButton("? API", hudPillBtnStyle);
        helpToggleBtn.setName("apiHelpToggle");
        helpToggleBtn.addListener(onAction(() -> setHelpDrawerOpen(!helpDrawerOpen)));
        TextButton termCloseBtn = new TextButton("X", hudPillBtnStyle);
        termCloseBtn.setName("roverTerminalClose");
        termCloseBtn.addListener(onAction(null, world::closePanel));
        terminal.getTitleTable().add(helpToggleBtn).height(24f).padRight(6f);
        terminal.getTitleTable().add(termCloseBtn).width(26f).height(24f).padRight(4f);

        Table selector = new Table();
        puzzleOneButton = new TextButton("P1 Panen", hudPillBtnStyle);
        puzzleTwoButton = new TextButton("P2 [x]", hudPillBtnStyle);
        puzzleOneButton.setName("selectPuzzle1"); puzzleTwoButton.setName("selectPuzzle2");
        puzzleOneButton.addListener(onAction(() -> changePuzzle(PuzzleDefinition.ONE)));
        puzzleTwoButton.addListener(onAction(() -> changePuzzle(PuzzleDefinition.TWO)));
        puzzleThreeButton = new TextButton("P3 [x]", hudPillBtnStyle);
        puzzleThreeButton.setName("selectPuzzle3");
        puzzleThreeButton.addListener(onAction(() -> changePuzzle(PuzzleDefinition.THREE)));
        puzzleFourButton = new TextButton("P4 [x]", hudPillBtnStyle);
        puzzleFourButton.setName("selectPuzzle4");
        puzzleFourButton.addListener(onAction(() -> changePuzzle(PuzzleDefinition.FOUR)));
        puzzleFiveButton = new TextButton("P5 [x]", hudPillBtnStyle);
        puzzleFiveButton.setName("selectPuzzle5");
        puzzleFiveButton.addListener(onAction(() -> changePuzzle(PuzzleDefinition.FIVE)));
        selector.add(puzzleOneButton).padRight(6f);
        selector.add(puzzleTwoButton).padRight(6f);
        selector.add(puzzleThreeButton).padRight(6f);
        selector.add(puzzleFourButton).padRight(6f);
        selector.add(puzzleFiveButton);
        terminal.add(selector).growX().minWidth(0).padBottom(4f).row();

        // 2a. Compact 1-Line Objective Strip
        Table goalStrip = new Table();
        goalStrip.setBackground(cardNeutralBg);
        goalStrip.pad(7f, 12f, 7f, 12f);
        goalSummaryLabel = new Label("Target: Panen 2/2 • Aksi 0/6", bodyStyle);
        goalStatusLabel = new Label("SIAP", emeraldStyle);
        goalStatusLabel.setAlignment(Align.right);
        goalStrip.add(goalSummaryLabel).growX().minWidth(0).left();
        goalStrip.add(goalStatusLabel).minWidth(72f).right().padLeft(10f).padRight(6f);
        terminal.add(goalStrip).growX().minWidth(0).padBottom(6f).row();

        // 2b. Flexible Scrollable Code Editor + Live Gutter
        editorPanel = new Table();
        editorPanel.setBackground(editorFocusHighBg);
        editorPanel.pad(6f, 10f, 6f, 10f);

        Table editorHeader = new Table();
        editorHeaderRangeLabel = new Label("Baris 1-6 / 6", hudMutedStyle);
        Label editorLangTag = new Label("Python • Edit kode lalu Run", hudMutedStyle);
        editorHeader.add(editorLangTag).growX().minWidth(0).left();
        editorHeader.add(editorHeaderRangeLabel).right();
        editorPanel.add(editorHeader).growX().minWidth(0).padBottom(4f).row();

        lineNumbersLabel = new Label("1\n2\n3\n4", monoStyle);
        lineNumbersLabel.setAlignment(Align.topRight);

        editor = new PythonCodeArea(
            "harvest()\nmove(\"east\")\nharvest()",
            editorStyle
        );
        editor.setName("puzzleEditor");
        editor.setPrefRows(5);

        Table editorBody = new Table();
        editorBody.add(lineNumbersLabel).width(28f).top().padRight(8f).padTop(4f);
        editorBody.add(editor).grow().minWidth(0).minHeight(90f);
        editorPanel.add(editorBody).grow().minWidth(0);

        editor.addListener(new InputListener() {
            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                int maxLine = Math.max(0, editor.getLines() - 1);
                int targetLine = Math.max(0, Math.min(maxLine, editor.getCursorLine() + (amountY > 0 ? 2 : -2)));
                editor.moveCursorLine(targetLine);
                updateVisibleEditorGutter();
                return true;
            }
        });

        terminal.add(editorPanel).grow().minWidth(0).minHeight(110f).padBottom(6f).row();

<<<<<<< Updated upstream
        // 2c. Compact Control Bar: Run, Stop, Reset, [Log] toggle
        Table actionBar = new Table();
        actionBar.defaults().height(32f);
        runButton = new TextButton("> Run", primaryEmeraldStyle);
        runButton.setName("runPuzzle");
        runButton.addListener(onAction(SoundBank.Sfx.RUN, () -> {
            coordinator.run(editor.getText());
            stage.setKeyboardFocus(editor);
=======
        Table selector = new Table();
        selector.defaults().height(26f).growX().uniformX().minWidth(0f).space(2f);
        puzzleOneButton = puzzleTab(PuzzleDefinition.ONE, hudPillBtnStyle, selector);
        puzzleTwoButton = puzzleTab(PuzzleDefinition.TWO, hudPillBtnStyle, selector);
        puzzleThreeButton = puzzleTab(PuzzleDefinition.THREE, hudPillBtnStyle, selector);
        puzzleFourButton = puzzleTab(PuzzleDefinition.FOUR, hudPillBtnStyle, selector);
        puzzleFiveButton = puzzleTab(PuzzleDefinition.FIVE, hudPillBtnStyle, selector);
        puzzleSixButton = puzzleTab(PuzzleDefinition.SIX, hudPillBtnStyle, selector);
        puzzleSevenButton = puzzleTab(PuzzleDefinition.SEVEN, hudPillBtnStyle, selector);
        puzzleEightButton = puzzleTab(PuzzleDefinition.EIGHT, hudPillBtnStyle, selector);
        puzzleNineButton = puzzleTab(PuzzleDefinition.NINE, hudPillBtnStyle, selector);
        puzzleB1Button = puzzleTab(PuzzleDefinition.B1, hudPillBtnStyle, selector);
        missionWindow.body().add(selector).growX().minWidth(0f).padBottom(8f).row();

        Table missionText = new Table();
        missionText.top().left().padLeft(4f).padRight(10f);
        missionText.defaults().growX().minWidth(0f).left();
        missionTitleLabel = wrapLabel("", amberStyle);
        goalStatusLabel = new Label("SIAP", consoleTitleStyle);
        Table missionHeader = new Table();
        missionHeader.add(missionTitleLabel).growX().minWidth(0f).left();
        missionHeader.add(goalStatusLabel).right().padLeft(8f);
        missionText.add(missionHeader).padBottom(6f).row();
        goalSummaryLabel = wrapLabel("", mutedStyle);
        missionText.add(goalSummaryLabel).padBottom(8f).row();
        puzzleHintLabel = wrapLabel("", bodyStyle);
        missionText.add(puzzleHintLabel).padBottom(8f).row();
        missionLimitsLabel = wrapLabel("", mutedStyle);
        missionText.add(missionLimitsLabel).padBottom(8f).row();
        missionText.add(new Label("Fungsi", cyanStyle)).padBottom(6f).row();
        missionApiLabel = wrapLabel("", mutedStyle);
        missionText.add(missionApiLabel).padBottom(10f).row();
        nextHintBtn = new TextButton("Petunjuk (1/3)", softBtnStyle);
        nextHintBtn.setName("nextHint");
        nextHintBtn.addListener(onAction(() -> {
            if (helpTier < PuzzleDefinition.HINT_TIERS) helpTier++;
>>>>>>> Stashed changes
        }));

        stopButton = new TextButton("Stop", stopAmberStyle);
        stopButton.setName("stopPuzzle");
        stopButton.addListener(onAction(SoundBank.Sfx.STOP, () -> {
            coordinator.stop();
            stage.setKeyboardFocus(editor);
        }));

        resetButton = new TextButton("Reset", softBtnStyle);
        resetButton.setName("resetPuzzle");
        resetButton.addListener(onAction(SoundBank.Sfx.STOP, () -> {
            coordinator.reset();
            stage.setKeyboardFocus(editor);
        }));

        logToggleBtn = new TextButton("Log", hudPillBtnStyle);
        logToggleBtn.setName("logToggleBtn");
        logToggleBtn.addListener(onAction(() -> {
            logManualExpanded = !logManualExpanded;
            syncPuzzle();
        }));

        actionBar.add(runButton).minWidth(86f).padRight(6f);
        actionBar.add(stopButton).minWidth(68f).padRight(6f);
        actionBar.add(resetButton).minWidth(72f);
        actionBar.add().expandX();
        actionBar.add(logToggleBtn).minWidth(68f);
        terminal.add(actionBar).growX().minWidth(0).padBottom(4f).row();

        // 2d. Contextual Collapsible Output & Post-Success Row
        consoleBox = new Table();
        consoleBox.setClip(true);
        consoleBox.setBackground(consoleNormalBg);
        consoleBox.pad(7f, 10f, 7f, 10f);

        consoleTitleLabel = new Label("Siap dijalankan", consoleTitleStyle);
        consoleBox.add(consoleTitleLabel).growX().minWidth(0).left().padBottom(3f).row();

        consoleDetailLabel = wrapLabel("", mutedStyle);
        consoleScroll = new ScrollPane(consoleDetailLabel, scrollStyle);
        consoleScroll.setScrollingDisabled(true, false);
        consoleScroll.setFadeScrollBars(false);
        consoleScroll.setOverscroll(false, false);
        consoleBox.add(consoleScroll).grow().minWidth(0).minHeight(0f).row();

        successSummaryRow = new Table();
        successSummaryLabel = wrapLabel("2 tanaman dipanen!", emeraldStyle);
        retryButton = new TextButton("Coba lagi", softBtnStyle);
        retryButton.setName("retryPuzzle");
        retryButton.addListener(onAction(SoundBank.Sfx.STOP, () -> {
            coordinator.reset();
            stage.setKeyboardFocus(editor);
        }));
        returnHabitatButton = new TextButton("Kembali", primaryCyanStyle);
        returnHabitatButton.setName("returnHabitatPuzzle");
        returnHabitatButton.addListener(onAction(null, world::closePanel));
        successSummaryRow.add(successSummaryLabel).growX().minWidth(0).left();
        successSummaryRow.add(retryButton).height(28f).padRight(6f);
        successSummaryRow.add(returnHabitatButton).height(28f);
        successSummaryRowCell = consoleBox.add(successSummaryRow).growX().minWidth(0);

        consoleBoxCell = terminal.add(consoleBox).growX().minWidth(0);
        terminal.row();

        // 2e. Subtle Bottom Resize Handle Indicator
        Table gripBar = new Table();
        Label gripHint = new Label("Tarik tepi/sudut untuk resize", new LabelStyle(hudFont, COL_TEXT_MUTED));
        Image gripIcon = new Image(makeResizeGripDrawable());
        gripBar.add(gripHint).left().expandX();
        gripBar.add(gripIcon).right().size(14f, 14f);
        terminal.add(gripBar).growX().minWidth(0).padTop(3f);

        // Focus glow sync
        stage.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                boolean focused = event.getTarget() == editor;
                editorPanel.setBackground(focused
                    ? (highContrastFocus ? editorFocusHighBg : editorFocusStdBg)
                    : editorNormalBg);
                return false;
            }
        });

        // --- 3. Optional Floating [?] API Popover beside Terminal ---
        helpDrawer = createBaseWindow(" REFERENSI PYTHON API", glassWindowStyle, 336f, 294f);
        Table apiBody = new Table();
        apiBody.setBackground(cardNeutralBg);
        apiBody.pad(10f, 12f, 10f, 12f);
        puzzleHintLabel = wrapLabel("", bodyStyle);
        apiBody.add(puzzleHintLabel).growX().minWidth(0).left().padBottom(8f).row();
        nextHintBtn = new TextButton("Petunjuk berikutnya (1/3)", softBtnStyle);
        nextHintBtn.setName("nextHint");
        nextHintBtn.addListener(onAction(() -> {
            if (helpTier < PuzzleDefinition.HINT_TIERS) helpTier++;
        }));
        apiBody.add(nextHintBtn).height(30f).left().padBottom(10f).row();
        apiBody.add(wrapLabel("harvest() — Panen petak aktif (1 aksi)", bodyStyle)).growX().minWidth(0).left().padBottom(6f).row();
        apiBody.add(wrapLabel("move(\"east\"|\"west\"|\"north\"|\"south\") — Gerak rover (1 aksi)", bodyStyle)).growX().minWidth(0).left().padBottom(6f).row();
        apiBody.add(wrapLabel("can_harvest() — Cek tanaman matang (gratis)", mutedStyle)).growX().minWidth(0).left().padBottom(6f).row();
        apiBody.add(wrapLabel("get_pos() — Koordinat rover (x, y) (gratis)", mutedStyle)).growX().minWidth(0).left();
        apiBody.row();
        apiBody.add(wrapLabel("P4: needs_water() — cek petak kering; water() — pakai 1 aksi dan 1 air bila tersedia.", mutedStyle)).growX().minWidth(0).left();
        ScrollPane apiScroll = new ScrollPane(apiBody, new ScrollPane.ScrollPaneStyle());
        apiScroll.setScrollingDisabled(true, false); apiScroll.setFadeScrollBars(false);
        helpDrawer.add(apiScroll).grow().minWidth(0).minHeight(0f).pad(4f, 10f, 8f, 10f).row();
        TextButton closeApiBtn = new TextButton("Tutup [?]", softBtnStyle);
        closeApiBtn.addListener(onAction(() -> {
            helpDrawerOpen = false;
            helpDrawer.setVisible(false);
        }));
        helpDrawer.add(closeApiBtn).height(30f).right().pad(0f, 10f, 8f, 10f);

        // --- 4. Field Log [J] ---
        fieldLogWindow = createBaseWindow(" CATATAN LAPANGAN", glassWindowStyle, 520f, 300f);
        Table logCard = new Table();
        logCard.setBackground(cardNeutralBg);
        logCard.pad(12f, 14f, 12f, 14f);
        logHeaderLabel = new Label("", cyanStyle);
        logCard.add(logHeaderLabel).growX().minWidth(0).left().padBottom(8f).row();
        for (int i = 0; i < logNoteLabels.length; i++) {
            logNoteLabels[i] = wrapLabel("", i == 0 ? bodyStyle : mutedStyle);
            logCard.add(logNoteLabels[i]).growX().minWidth(0).left().padBottom(i < logNoteLabels.length - 1 ? 6f : 0f).row();
        }
        fieldLogWindow.add(logCard).growX().minWidth(0).pad(4f, 10f, 10f, 10f).row();
        TextButton closeLogBtn = new TextButton("Tutup [Esc]", primaryCyanStyle);
        closeLogBtn.addListener(onAction(null, () -> closeAuxOverlays()));
        fieldLogWindow.add(closeLogBtn).height(32f).right().pad(0f, 10f, 8f, 10f);

        // --- 5. Mission Map [M] ---
        missionMapWindow = createBaseWindow(" PETA MISI OUTPOST", glassWindowStyle, 650f, 520f);
        p1MissionCard = new Table();
        p1MissionCard.setBackground(cardCyanBg);
        p1MissionCard.pad(10f, 12f, 10f, 12f);
        p1MissionStatusLabel = new Label("P1 • TERSEDIA", cyanStyle);
        p1MissionDetailLabel = wrapLabel("Panen dua tanaman matang Bio-Dome (0,0) & (1,0).", mutedStyle);
        p1MissionCard.add(p1MissionStatusLabel).growX().minWidth(0).left().row();
        p1MissionCard.add(p1MissionDetailLabel).growX().minWidth(0).left().padTop(4f);
        missionMapWindow.add(p1MissionCard).growX().minWidth(0).pad(4f, 10f, 8f, 10f).row();

        p2MissionStatusLabel = wrapLabel("P2 Loop: selesaikan P1 untuk membuka.", mutedStyle);
        missionMapWindow.add(p2MissionStatusLabel).growX().minWidth(0).pad(4f, 10f, 8f, 10f).row();
        p3MissionStatusLabel = wrapLabel("P3 Sensor: selesaikan P2 untuk membuka.", mutedStyle);
        missionMapWindow.add(p3MissionStatusLabel).growX().minWidth(0).pad(4f, 10f, 8f, 10f).row();
        p4MissionStatusLabel = wrapLabel("P4 Irigasi: selesaikan P3 untuk membuka.", mutedStyle);
        missionMapWindow.add(p4MissionStatusLabel).growX().minWidth(0).pad(4f, 10f, 8f, 10f).row();
        p5MissionStatusLabel = wrapLabel("P5 Kebun Berubah: selesaikan P4 untuk membuka.", mutedStyle);
<<<<<<< Updated upstream
        missionMapWindow.add(p5MissionStatusLabel).growX().minWidth(0).pad(4f, 10f, 8f, 10f).row();
=======
        missionMapBody.add(p5MissionStatusLabel).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();
        p6MissionStatusLabel = wrapLabel("P6 Rutinitas Perawatan: selesaikan P5 untuk membuka.", mutedStyle);
        missionMapBody.add(p6MissionStatusLabel).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();
        p7MissionStatusLabel = wrapLabel("P7 Periksa Jalur Pompa: selesaikan P6 untuk membuka.", mutedStyle);
        missionMapBody.add(p7MissionStatusLabel).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();
        p8MissionStatusLabel = wrapLabel("P8 Lorong Buntu: selesaikan P7 untuk membuka.", mutedStyle);
        missionMapBody.add(p8MissionStatusLabel).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();
        p9MissionStatusLabel = wrapLabel("P9 Pulihkan Pompa Utama: selesaikan P8 untuk membuka.", mutedStyle);
        missionMapBody.add(p9MissionStatusLabel).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();
        b1MissionStatusLabel = wrapLabel("B1 Akar Kebun: selesaikan P9 untuk membuka.", mutedStyle);
        missionMapBody.add(b1MissionStatusLabel).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();
>>>>>>> Stashed changes

        Table accountCard = new Table();
        accountCard.setBackground(cardNeutralBg);
        accountCard.pad(8f, 12f, 8f, 12f);
        Label accountTitle = new Label("Akun dan rekor tersimpan", hudBoldStyle);
        accountCard.add(accountTitle).growX().minWidth(0).left().colspan(3).row();

        backendUsernameField = new TextField("", editorStyle);
        backendUsernameField.setMessageText("Nama akun");
        backendPasswordField = new TextField("", editorStyle);
        backendPasswordField.setMessageText("Kata sandi (min. 8 karakter)");
        backendPasswordField.setPasswordMode(true);
        backendPasswordField.setPasswordCharacter('*');

        accountCard.add(backendUsernameField).growX().minWidth(0).height(32f).padTop(6f).padRight(6f);
        accountCard.add(backendPasswordField).growX().minWidth(0).height(32f).padTop(6f).row();

        backendRegisterButton = new TextButton("Daftar", softBtnStyle);
        backendRegisterButton.addListener(onAction(this::registerBackendAccount));
        backendLoginButton = new TextButton("Masuk", primaryCyanStyle);
        backendLoginButton.addListener(onAction(this::loginBackendAccount));
        backendLogoutButton = new TextButton("Keluar", softBtnStyle);
        backendLogoutButton.addListener(onAction(this::logoutBackendAccount));

        accountCard.add(backendRegisterButton).height(30f).growX().padTop(6f).padRight(4f);
        accountCard.add(backendLoginButton).height(30f).growX().padTop(6f).padRight(4f);
        accountCard.add(backendLogoutButton).height(30f).growX().padTop(6f).row();

        Table scorePuzzleTabs = new Table();
        for (PuzzleDefinition puzzle : PuzzleDefinition.values()) {
            TextButton tab = new TextButton("P" + puzzle.number(), hudPillBtnStyle);
            tab.addListener(onAction(() -> selectScorePuzzle(puzzle)));
            scorePuzzleTabs.add(tab).height(24f).growX().padRight(4f);
        }
        accountCard.add(scorePuzzleTabs).growX().minWidth(0).colspan(3).padTop(6f).row();

        backendBestScoreLabel = new Label("Rekor P1: masuk untuk melihat", mutedStyle);
        accountCard.add(backendBestScoreLabel).growX().minWidth(0).left().colspan(3).padTop(4f).row();

        Table leaderboardRow = new Table();
        backendLeaderboardLabel = wrapLabel("Papan skor P1: tekan Muat skor", mutedStyle);
        leaderboardRow.add(backendLeaderboardLabel).growX().minWidth(0).left().padRight(8f);
        TextButton refreshLeaderboardButton = new TextButton("Muat skor", softBtnStyle);
        refreshLeaderboardButton.addListener(onAction(this::refreshBackendLeaderboard));
        leaderboardRow.add(refreshLeaderboardButton).height(30f).right();
        accountCard.add(leaderboardRow).growX().minWidth(0).colspan(3).padTop(6f).row();

        saveScoreButton = new TextButton("Coba simpan skor P1 lagi", softBtnStyle);
        saveScoreButton.addListener(onAction(() -> saveCurrentScore(coordinator.view())));
        saveScoreButtonCell = accountCard.add(saveScoreButton).height(0f).growX().colspan(3).padTop(0f);
        accountCard.row();

        backendStatusLabel = wrapLabel("Masuk agar rekor tersimpan di backend lokal.", mutedStyle);
        accountCard.add(backendStatusLabel).growX().minWidth(0).left().colspan(3).padTop(4f);
        missionMapWindow.add(accountCard).growX().minWidth(0).pad(0f, 10f, 8f, 10f).row();

        Table pGrid = new Table();
        pGrid.defaults().pad(4f).growX().minWidth(0);
<<<<<<< Updated upstream
        for (int p = 6; p <= 9; p++) {
            Table c = new Table();
            c.setBackground(cardNeutralBg);
            c.pad(7f, 10f, 7f, 10f);
            c.add(new Label("P" + p + " • BELUM TERSEDIA", hudMutedStyle)).left().growX().minWidth(0);
            pGrid.add(c);
            if ((p - 1) % 2 == 0) pGrid.row();
        }
        missionMapWindow.add(pGrid).growX().minWidth(0).pad(0f, 6f, 8f, 6f).row();
=======
        missionMapBody.add(pGrid).growX().minWidth(0).pad(0f, 0f, 8f, 0f).row();

        ScrollPane missionMapScroll = new ScrollPane(missionMapBody, scrollStyle);
        missionMapScroll.setName("missionMapScroll");
        missionMapScroll.setScrollingDisabled(true, false);
        missionMapScroll.setFadeScrollBars(false);
        missionMapScroll.setOverscroll(false, false);
        missionMapWindow.add(missionMapScroll).grow().minSize(0f).pad(4f, 6f, 8f, 6f).row();

>>>>>>> Stashed changes
        TextButton closeMissionBtn = new TextButton("Tutup [Esc]", primaryCyanStyle);
        closeMissionBtn.addListener(onAction(null, () -> closeAuxOverlays()));
        missionMapWindow.add(closeMissionBtn).height(32f).right().pad(0f, 10f, 8f, 10f);

        // --- 6. Settings [O] ---
        settingsWindow = createBaseWindow(" SETELAN & AKSESIBILITAS", glassWindowStyle, 480f, 332f);
        Table optCard = new Table();
        optCard.setBackground(cardNeutralBg);
        optCard.pad(10f, 12f, 10f, 12f);
        optCard.defaults().height(34f).padBottom(8f);

        reducedMotionBtn = new TextButton("", softBtnStyle);
        reducedMotionBtn.addListener(onAction(() -> { setReducedMotion(!reducedMotion); refreshSettingsLabels(); }));
        soundBtn = new TextButton("", softBtnStyle);
        soundBtn.addListener(onAction(null, () -> {
            SoundBank.setMuted(!SoundBank.isMuted());
            refreshSettingsLabels();
            SoundBank.play(SoundBank.Sfx.CLICK);
        }));
        highContrastBtn = new TextButton("", softBtnStyle);
        highContrastBtn.addListener(onAction(() -> {
            setHighContrastFocus(!highContrastFocus);
            refreshSettingsLabels();
        }));
        previewVisualBtn = new TextButton("", softBtnStyle);
        previewVisualBtn.setName("previewVisualBtn");
        previewVisualBtn.addListener(onAction(() -> {
            outpostRestored = !outpostRestored;
            saveSettings();
            refreshSettingsLabels();
        }));

        optCard.add(reducedMotionBtn).growX().minWidth(0).row();
        optCard.add(soundBtn).growX().minWidth(0).row();
        optCard.add(highContrastBtn).growX().minWidth(0).row();
        optCard.add(previewVisualBtn).growX().minWidth(0).padBottom(0f);
        settingsWindow.add(optCard).growX().minWidth(0).pad(4f, 10f, 10f, 10f).row();
        TextButton closeSettingsBtn = new TextButton("Tutup [Esc]", primaryCyanStyle);
        closeSettingsBtn.addListener(onAction(null, () -> closeAuxOverlays()));
        settingsWindow.add(closeSettingsBtn).height(32f).right().pad(0f, 10f, 8f, 10f);

        // --- 7. Floating Emote Picker (4 options when clicking astronaut) ---
        emoteMenu = new Table();
        emoteMenu.setName("emoteMenu");
        emoteMenu.setBackground(cardCyanBg);
        emoteMenu.pad(8f, 10f, 9f, 10f);
        emoteMenu.setVisible(false);

        Label emoteHeader = new Label("PILIH EMOTE", hudBoldStyle);
        emoteHeader.setColor(COL_CYAN);
        emoteMenu.add(emoteHeader).colspan(2).center().padBottom(6f).row();

        TextureRegion[][] emoteIconFrames = loadPixelSheet("habitat/astronaut_emotes_sheet.png", 64, 56);
        Button.ButtonStyle emoteBtnStyle = new Button.ButtonStyle();
        emoteBtnStyle.up = softBtnStyle.up;
        emoteBtnStyle.over = softBtnStyle.over;
        emoteBtnStyle.down = softBtnStyle.down;
        emoteBtnStyle.focused = softBtnStyle.focused;

        HabitatWorld.Emote[] emotes = HabitatWorld.Emote.values();
        for (int i = 0; i < emotes.length; i++) {
            final HabitatWorld.Emote emote = emotes[i];
            Button btn = new Button(emoteBtnStyle);
            btn.setName("emoteBtn_" + emote.name());
            btn.pad(4f, 8f, 4f, 10f);
            if (emoteIconFrames != null && i < emoteIconFrames.length && emote.iconFrame < emoteIconFrames[i].length) {
                Image icon = new Image(new TextureRegionDrawable(emoteIconFrames[i][emote.iconFrame]));
                icon.setScaling(Scaling.fit);
                btn.add(icon).size(30f, 26f).padRight(6f);
            }
            Label emoteLbl = new Label(emote.label, hudBoldStyle);
            btn.add(emoteLbl).left();
            btn.addListener(onAction(SoundBank.Sfx.EMOTE, () -> {
                world.playEmote(emote);
                closeEmoteMenu();
            }));
            emoteMenu.add(btn).width(124f).height(36f).pad(3f);
            if (i % 2 == 1) emoteMenu.row();
        }
        emoteMenu.pack();

        exitDialog = new ExitConfirmationDialog(
            glassWindowStyle,
            new LabelStyle(uiFont, COL_TEXT_SECONDARY),
            primaryCyanStyle,
            exitButtonStyle
        );

        stage.addActor(emoteMenu);
        stage.addActor(inspection);
        stage.addActor(terminal);
        stage.addActor(helpDrawer);
        stage.addActor(fieldLogWindow);
        stage.addActor(missionMapWindow);
        stage.addActor(settingsWindow);

        // Global shortcuts [M] [J] [O] when terminal not focused
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (world.mode() == HabitatWorld.Mode.EXPLORING) {
                    if (isExitConfirmationOpen()) return false;
                    if (keycode == Keys.M) { toggleAuxOverlay(AuxOverlay.MISSION_MAP); return true; }
                    if (keycode == Keys.J) { toggleAuxOverlay(AuxOverlay.FIELD_LOG); return true; }
                    if (keycode == Keys.O) { toggleAuxOverlay(AuxOverlay.SETTINGS); return true; }
                }
                return false;
            }
        });

        refreshSettingsLabels();
        syncPuzzle();
        if (scoreBackend.isLoggedIn()) {
            backendStatusLabel.setText("Login sebagai " + scoreBackend.getUsername() + ".");
            refreshBackendBestScore();
        }
    }

    public Stage stage() { return stage; }
    public boolean hasOpenOverlay() { return activeOverlay != AuxOverlay.NONE || isExitConfirmationOpen(); }
    public boolean isExitConfirmationOpen() { return exitDialog.hasParent(); }
    public boolean isEmoteMenuOpen() { return emoteMenu.isVisible(); }

    public void closeEmoteMenu() {
        emoteMenu.setVisible(false);
    }

    public void toggleEmoteMenu(Viewport worldViewport) {
        if (world.mode() != HabitatWorld.Mode.EXPLORING || hasOpenOverlay()) {
            closeEmoteMenu();
            return;
        }
        if (emoteMenu.isVisible()) {
            closeEmoteMenu();
        } else {
            emoteMenu.setVisible(true);
            emoteMenu.pack();
            emoteMenu.toFront();
            positionEmoteMenu(worldViewport);
            SoundBank.play(SoundBank.Sfx.CLICK);
        }
    }

    public void positionEmoteMenu(Viewport worldViewport) {
        if (!emoteMenu.isVisible() || worldViewport == null) return;
        emoteWorldTmp.set(
            world.x() + HabitatWorld.PLAYER_WIDTH * 0.5f,
            world.y() + HabitatWorld.PLAYER_HEIGHT + 12f,
            0f
        );
        worldViewport.project(emoteWorldTmp);
        emoteStageTmp.set(emoteWorldTmp.x, Gdx.graphics.getHeight() - emoteWorldTmp.y);
        stage.screenToStageCoordinates(emoteStageTmp);

        float sw = stage.getViewport().getWorldWidth();
        float sh = stage.getViewport().getWorldHeight();
        float menuW = emoteMenu.getWidth();
        float menuH = emoteMenu.getHeight();
        float targetX = Math.max(10f, Math.min(sw - menuW - 10f, emoteStageTmp.x - menuW * 0.5f));
        float targetY = emoteStageTmp.y + 8f;
        if (targetY + menuH > sh - 52f) {
            targetY = Math.max(48f, emoteStageTmp.y - menuH - 46f);
        }
        targetY = Math.max(48f, Math.min(sh - menuH - 52f, targetY));
        emoteMenu.setPosition(Math.round(targetX), Math.round(targetY));
    }

    public void showExitConfirmation() {
        closeEmoteMenu();
        exitDialog.open(stage);
    }

    public void setHelpDrawerOpen(boolean open) {
        helpDrawerOpen = open;
        helpDrawer.setVisible(world.mode() == HabitatWorld.Mode.TERMINAL && helpDrawerOpen);
        positionHelpDrawerNextToTerminal();
        if (helpDrawer.isVisible()) helpDrawer.toFront();
    }

    public void toggleAuxOverlay(AuxOverlay overlay) {
        if (world.mode() != HabitatWorld.Mode.EXPLORING) return;
        activeOverlay = (activeOverlay == overlay) ? AuxOverlay.NONE : overlay;
        SoundBank.play(activeOverlay == AuxOverlay.NONE ? SoundBank.Sfx.PANEL_CLOSE : SoundBank.Sfx.PANEL_OPEN);
        updateAuxOverlayVisibility();
        if (activeOverlay == AuxOverlay.MISSION_MAP) {
            selectScorePuzzle(coordinator.view().puzzle());
        }
    }

    private void selectScorePuzzle(PuzzleDefinition puzzle) {
        selectedScorePuzzle = puzzle;
        refreshBackendLeaderboard();
        if (scoreBackend.isLoggedIn()) {
            refreshBackendBestScore();
        } else {
            backendBestScoreLabel.setText("Rekor P" + puzzle.number() + ": masuk untuk melihat");
        }
    }

    public void closeAuxOverlays() {
        if (activeOverlay != AuxOverlay.NONE) {
            SoundBank.play(SoundBank.Sfx.PANEL_CLOSE);
        }
        activeOverlay = AuxOverlay.NONE;
        updateAuxOverlayVisibility();
    }

    private void updateAuxOverlayVisibility() {
        if (activeOverlay != AuxOverlay.NONE) closeEmoteMenu();
        fieldLogWindow.setVisible(activeOverlay == AuxOverlay.FIELD_LOG);
        missionMapWindow.setVisible(activeOverlay == AuxOverlay.MISSION_MAP);
        settingsWindow.setVisible(activeOverlay == AuxOverlay.SETTINGS);
        if (fieldLogWindow.isVisible()) { centerWindow(fieldLogWindow); fieldLogWindow.toFront(); }
        if (missionMapWindow.isVisible()) { centerWindow(missionMapWindow); missionMapWindow.toFront(); }
        if (settingsWindow.isVisible()) { centerWindow(settingsWindow); settingsWindow.toFront(); }
    }

    public void sync() {
        syncPuzzle();
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE) && activeOverlay != AuxOverlay.NONE) {
            closeAuxOverlays();
        }
        HabitatWorld.Mode mode = world.mode();
        if (shown != mode) {
            if (shown != null) {
                SoundBank.play(mode == HabitatWorld.Mode.EXPLORING
                    ? SoundBank.Sfx.PANEL_CLOSE
                    : SoundBank.Sfx.PANEL_OPEN);
            }
            if (mode != HabitatWorld.Mode.EXPLORING) {
                activeOverlay = AuxOverlay.NONE;
                closeEmoteMenu();
            }
            stage.unfocusAll();
            inspection.setVisible(mode == HabitatWorld.Mode.INSPECTION);
            terminal.setVisible(mode == HabitatWorld.Mode.TERMINAL);
            helpDrawer.setVisible(mode == HabitatWorld.Mode.TERMINAL && helpDrawerOpen);
            updateAuxOverlayVisibility();
            if (mode == HabitatWorld.Mode.TERMINAL) {
                terminal.toFront();
                positionHelpDrawerNextToTerminal();
                if (helpDrawer.isVisible()) helpDrawer.toFront();
                stage.setKeyboardFocus(editor);
            } else if (mode == HabitatWorld.Mode.INSPECTION) {
                centerWindow(inspection);
                inspection.toFront();
                stage.setKeyboardFocus(inspection);
            }
            shown = mode;
        }

        if (mode == HabitatWorld.Mode.EXPLORING) {
            modeBadge.setText(activeOverlay == AuxOverlay.NONE ? "OUTPOST" : activeOverlay.name());
            modeBadge.setColor(COL_EMERALD);
        } else if (mode == HabitatWorld.Mode.INSPECTION) {
            modeBadge.setText("TELEMETRI");
            modeBadge.setColor(COL_CYAN);
        } else {
            modeBadge.setText("ROVER IDE");
            modeBadge.setColor(COL_AMBER);
        }

        editorPanel.setBackground(stage.getKeyboardFocus() == editor
            ? (highContrastFocus ? editorFocusHighBg : editorFocusStdBg)
            : editorNormalBg);
        updateVisibleEditorGutter();

        HabitatWorld.Facility nearby = world.nearbyFacility();
        if (mode != HabitatWorld.Mode.EXPLORING) {
            bottomPromptBox.setBackground(promptModalBg);
            prompt.setText(mode == HabitatWorld.Mode.TERMINAL
                ? "Editor Rover aktif (tarik sudut untuk resize) | [Esc] kembali ke Outpost"
                : "Panel Telemetri aktif | Tekan [Esc] untuk kembali");
        } else if (activeOverlay != AuxOverlay.NONE) {
            bottomPromptBox.setBackground(promptModalBg);
            prompt.setText("Overlay aktif | Tekan [Esc] untuk tutup");
        } else if (nearby == HabitatWorld.Facility.ROVER) {
            bottomPromptBox.setBackground(promptNearBg);
            prompt.setText("Klik Rover atau tekan [E] untuk edit kode Python");
        } else if (nearby == HabitatWorld.Facility.PANEL) {
            bottomPromptBox.setBackground(promptNearBg);
            prompt.setText("[E] atau klik Panel Telemetri untuk melihat briefing P1");
        } else {
            bottomPromptBox.setBackground(promptIdleBg);
            prompt.setText("[WASD] Jelajah Outpost • Ikuti jalur menuju Bio-Dome Timur & klik Rover");
        }
    }

    private void changePuzzle(PuzzleDefinition selected) {
        PuzzleDefinition previous = coordinator.view().puzzle();
        if (previous == selected) return;
        String draft = editor.getText();
        if (!coordinator.selectPuzzle(selected)) return;
        drafts.put(previous, draft);
        editor.setText(drafts.getOrDefault(selected, selected.starter()));
        editor.setCursorPosition(editor.getText().length());
        stage.setKeyboardFocus(editor);
    }

    private void registerBackendAccount() {
        String username = backendUsernameField.getText().trim();
        String password = backendPasswordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            backendStatusLabel.setText("Isi nama akun dan kata sandi dulu.");
            return;
        }

        try {
            scoreBackend.register(username, password);
            backendStatusLabel.setText("Akun dibuat. Tekan Masuk dengan kata sandi yang sama.");
        } catch (Exception error) {
            backendStatusLabel.setText("Daftar gagal: " + ScoreBackendClient.errorMessage(error));
        }
    }

    private void loginBackendAccount() {
        String username = backendUsernameField.getText().trim();
        String password = backendPasswordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            backendStatusLabel.setText("Isi nama akun dan kata sandi dulu.");
            return;
        }

        try {
            scoreBackend.login(username, password);
            backendPasswordField.setText("");
            backendStatusLabel.setText("Login sebagai " + scoreBackend.getUsername() + ".");
            refreshBackendBestScore();
            syncPuzzle();
        } catch (Exception error) {
            backendStatusLabel.setText("Login gagal: " + ScoreBackendClient.errorMessage(error));
        }
    }

    private void logoutBackendAccount() {
        try {
            scoreBackend.logout();
            backendStatusLabel.setText("Kamu sudah keluar dari akun.");
            backendBestScoreLabel.setText("Rekor P" + selectedScorePuzzle.number() + ": masuk untuk melihat");
            syncPuzzle();
        } catch (Exception error) {
            backendStatusLabel.setText("Gagal keluar: " + ScoreBackendClient.errorMessage(error));
        }
    }

    private void refreshBackendBestScore() {
        String tag = "P" + selectedScorePuzzle.number();
        try {
            Integer bestScore = scoreBackend.getBestScore(selectedScorePuzzle);

            if (bestScore == null) {
                backendBestScoreLabel.setText("Rekor " + tag + ": belum ada skor");
            } else {
                backendBestScoreLabel.setText("Rekor terbaik " + tag + ": " + bestScore + " aksi");
            }
        } catch (Exception error) {
            backendBestScoreLabel.setText("Rekor " + tag + " belum bisa dimuat.");
        }
    }

    private void refreshBackendLeaderboard() {
        String tag = "P" + selectedScorePuzzle.number();
        try {
            List<String> rows = scoreBackend.getLeaderboard(selectedScorePuzzle);
            if (rows.isEmpty()) {
                backendLeaderboardLabel.setText("Papan skor " + tag + ": belum ada skor.");
                return;
            }

            StringBuilder text = new StringBuilder("Papan skor " + tag + " (aksi paling sedikit):");
            int shown = Math.min(5, rows.size());
            for (int i = 0; i < shown; i++) {
                text.append("\n").append(rows.get(i));
            }
            backendLeaderboardLabel.setText(text.toString());
        } catch (Exception error) {
            backendLeaderboardLabel.setText("Papan skor " + tag + " belum bisa dimuat. Cek koneksi lalu coba lagi.");
        }
    }

    private void saveCurrentScore(RunCoordinator.View view) {
        if (view.status() != Status.SUCCESS) {
            backendStatusLabel.setText("Selesaikan puzzle dulu sebelum menyimpan skor.");
            return;
        }

        if (!scoreBackend.isLoggedIn()) {
            backendStatusLabel.setText("Masuk dulu agar skor bisa disimpan ke akunmu.");
            return;
        }

        if (scoreSubmissionGeneration != view.generation()) {
            scoreSubmissionGeneration = view.generation();
            scoreSubmissionId = UUID.randomUUID().toString();
        }

        scoreAttemptedGeneration = view.generation();

        PuzzleDefinition puzzle = view.puzzle();
        String tag = "P" + puzzle.number();
        try {
            int actionCount = puzzle.scenarioCount() > 1 ? view.totalActions() : view.snapshot().actionCount();
            int waterUsed = puzzle.scenarioCount() > 1 ? view.totalWaterUsed() : view.snapshot().waterUsed();
            scoreBackend.submitScore(scoreSubmissionId, puzzle, actionCount, waterUsed);
            scoreSavedGeneration = view.generation();
            selectedScorePuzzle = puzzle;
            backendStatusLabel.setText("Skor " + tag + " berhasil disimpan.");
            refreshBackendBestScore();
            refreshBackendLeaderboard();
        } catch (Exception error) {
            backendStatusLabel.setText("Skor " + tag + " belum tersimpan: " + ScoreBackendClient.errorMessage(error));
        }
    }

    private void syncPuzzle() {
        RunCoordinator.View view = coordinator.view();
        shownPuzzle = view;
        var snap = view.snapshot();

        boolean watering = view.puzzle().watering();
        int harvests = watering ? view.puzzle().targetCount() - snap.remainingTargets().size() : snap.harvestCount();
        int actions = snap.actionCount();
        int maxActions = view.puzzle().actionLimit();
        int targets = view.puzzle().targetCount();
<<<<<<< Updated upstream
        terminal.getTitleLabel().setText("ROVER BIO-DOME | PUZZLE " + view.puzzle().number());
        puzzleOneButton.setDisabled(!view.canRun());
        puzzleTwoButton.setDisabled(!view.canRun() || !coordinator.isCompleted(PuzzleDefinition.ONE));
        puzzleTwoButton.setText(coordinator.isCompleted(PuzzleDefinition.ONE) ? "P2 Loop" : "P2 [x]");
        p2MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.TWO) ? "P2 LOOP • SELESAI (SESI)" : coordinator.isCompleted(PuzzleDefinition.ONE) ? "P2 LOOP • TERSEDIA — pilih P2 pada terminal Rover." : "P2 LOOP • TERKUNCI — selesaikan P1.");
        puzzleThreeButton.setDisabled(!view.canRun() || !coordinator.isCompleted(PuzzleDefinition.TWO));
        puzzleThreeButton.setText(coordinator.isCompleted(PuzzleDefinition.TWO) ? "P3 Sensor" : "P3 [x]");
        p3MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.THREE) ? "P3 SENSOR • SELESAI (SESI)" : coordinator.isCompleted(PuzzleDefinition.TWO) ? "P3 SENSOR • TERSEDIA — pilih P3 pada terminal Rover." : "P3 SENSOR • TERKUNCI — selesaikan P2.");
        puzzleFourButton.setDisabled(!view.canRun() || !coordinator.isCompleted(PuzzleDefinition.THREE));
        puzzleFourButton.setText(coordinator.isCompleted(PuzzleDefinition.THREE) ? "P4 Irigasi" : "P4 [x]");
        p4MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.FOUR) ? "P4 IRIGASI • SELESAI (2 SKENARIO)" : coordinator.isCompleted(PuzzleDefinition.THREE) ? "P4 IRIGASI • TERSEDIA — kode sama, dua skenario." : "P4 IRIGASI • TERKUNCI — selesaikan P3.");
        puzzleFiveButton.setDisabled(!view.canRun() || !coordinator.isCompleted(PuzzleDefinition.FOUR));
        puzzleFiveButton.setText(coordinator.isCompleted(PuzzleDefinition.FOUR) ? "P5 Kebun" : "P5 [x]");
        p5MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.FIVE) ? "P5 KEBUN BERUBAH • SELESAI (3 SKENARIO)" : coordinator.isCompleted(PuzzleDefinition.FOUR) ? "P5 KEBUN BERUBAH • TERSEDIA — kode sama, 3 skenario." : "P5 KEBUN BERUBAH • TERKUNCI — selesaikan P4.");
=======
        terminal.getTitleLabel().setText(view.puzzle().fileName());
        syncPuzzleTab(puzzleOneButton, PuzzleDefinition.ONE, view, coordinator.isUnlocked(PuzzleDefinition.ONE));
        syncPuzzleTab(puzzleTwoButton, PuzzleDefinition.TWO, view, coordinator.isUnlocked(PuzzleDefinition.TWO));
        syncPuzzleTab(puzzleThreeButton, PuzzleDefinition.THREE, view, coordinator.isUnlocked(PuzzleDefinition.THREE));
        syncPuzzleTab(puzzleFourButton, PuzzleDefinition.FOUR, view, coordinator.isUnlocked(PuzzleDefinition.FOUR));
        syncPuzzleTab(puzzleFiveButton, PuzzleDefinition.FIVE, view, coordinator.isUnlocked(PuzzleDefinition.FIVE));
        syncPuzzleTab(puzzleSixButton, PuzzleDefinition.SIX, view, coordinator.isUnlocked(PuzzleDefinition.SIX));
        syncPuzzleTab(puzzleSevenButton, PuzzleDefinition.SEVEN, view, coordinator.isUnlocked(PuzzleDefinition.SEVEN));
        syncPuzzleTab(puzzleEightButton, PuzzleDefinition.EIGHT, view, coordinator.isUnlocked(PuzzleDefinition.EIGHT));
        syncPuzzleTab(puzzleNineButton, PuzzleDefinition.NINE, view, coordinator.isUnlocked(PuzzleDefinition.NINE));
        syncPuzzleTab(puzzleB1Button, PuzzleDefinition.B1, view, coordinator.isUnlocked(PuzzleDefinition.B1));
        p2MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.TWO) ? "P2 LOOP • SELESAI (SESI)" : coordinator.isUnlocked(PuzzleDefinition.TWO) ? "P2 LOOP • TERSEDIA — pilih P2 di jendela Misi Rover." : "P2 LOOP • TERKUNCI — selesaikan P1.");
        p3MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.THREE) ? "P3 SENSOR • SELESAI (SESI)" : coordinator.isUnlocked(PuzzleDefinition.THREE) ? "P3 SENSOR • TERSEDIA — pilih P3 di jendela Misi Rover." : "P3 SENSOR • TERKUNCI — selesaikan P2.");
        p4MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.FOUR) ? "P4 IRIGASI • SELESAI (2 SKENARIO)" : coordinator.isUnlocked(PuzzleDefinition.FOUR) ? "P4 IRIGASI • TERSEDIA — kode sama, dua skenario." : "P4 IRIGASI • TERKUNCI — selesaikan P3.");
        p5MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.FIVE) ? "P5 KEBUN BERUBAH • SELESAI (3 SKENARIO)" : coordinator.isUnlocked(PuzzleDefinition.FIVE) ? "P5 KEBUN BERUBAH • TERSEDIA — kode sama, 3 skenario." : "P5 KEBUN BERUBAH • TERKUNCI — selesaikan P4.");
        p6MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.SIX) ? "P6 RUTINITAS • SELESAI (2 SKENARIO)" : coordinator.isUnlocked(PuzzleDefinition.SIX) ? "P6 RUTINITAS • TERSEDIA — kebun 3x2, pakai fungsi def." : "P6 RUTINITAS • TERKUNCI — selesaikan P5.");
        p7MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.SEVEN) ? "P7 JALUR POMPA • SELESAI" : coordinator.isUnlocked(PuzzleDefinition.SEVEN) ? "P7 JALUR POMPA • TERSEDIA — pakai list & loop for." : "P7 JALUR POMPA • TERKUNCI — selesaikan P6.");
        p8MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.EIGHT) ? "P8 LORONG BUNTU • SELESAI" : coordinator.isUnlocked(PuzzleDefinition.EIGHT) ? "P8 LORONG BUNTU • TERSEDIA — pakai set & navigasi 3x2." : "P8 LORONG BUNTU • TERKUNCI — selesaikan P7.");
        p9MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.NINE) ? "P9 POMPA UTAMA • SELESAI" : coordinator.isUnlocked(PuzzleDefinition.NINE) ? "P9 POMPA UTAMA • TERSEDIA — rute ke (3, 1) & aktifkan." : "P9 POMPA UTAMA • TERKUNCI — selesaikan P8.");
        b1MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.B1) ? "B1 AKAR KEBUN • SELESAI (2 SKENARIO)" : coordinator.isUnlocked(PuzzleDefinition.B1) ? "B1 AKAR KEBUN • TERSEDIA — peta akar 7x5, dua skenario." : "B1 AKAR KEBUN • TERKUNCI — selesaikan " + PuzzleDefinition.B1.prerequisite().code() + ".");
>>>>>>> Stashed changes
        if (helpPuzzle != view.puzzle()) {
            helpPuzzle = view.puzzle();
            helpTier = 0;
            logHeaderLabel.setText("PUZZLE " + helpPuzzle.number() + " / 9");
            var notes = helpPuzzle.logNotes();
            for (int i = 0; i < logNoteLabels.length; i++) logNoteLabels[i].setText("• " + notes.get(i));
        }
        StringBuilder help = new StringBuilder(view.puzzle().instruction());
        for (int t = 1; t <= helpTier; t++) help.append("\n\nPetunjuk ").append(t).append(": ").append(view.puzzle().hint(t));
        puzzleHintLabel.setText(help.toString());
        boolean moreHints = helpTier < PuzzleDefinition.HINT_TIERS;
        nextHintBtn.setDisabled(!moreHints);
        nextHintBtn.setText(moreHints ? "Petunjuk berikutnya (" + (helpTier + 1) + "/" + PuzzleDefinition.HINT_TIERS + ")" : "Semua petunjuk dibuka");
        puzzleStats.setText("M1-P" + view.puzzle().number() + " | PANEN " + harvests + "/" + targets + " | AKSI " + actions + "/" + maxActions);
        goalSummaryLabel.setText("Panen " + harvests + "/" + targets + " • Aksi " + actions + "/" + maxActions);

        if (watering) {
            terminal.getTitleLabel().setText("P" + view.puzzle().number() + " IRIGASI | SKENARIO " + view.scenarioNumber() + "/" + view.scenarioCount());
            puzzleStats.setText("M2-P" + view.puzzle().number() + " | AIR " + snap.waterRemaining() + "/" + targets + " | SK " + view.scenarioNumber() + "/" + view.scenarioCount() + " | AKSI " + actions + "/" + maxActions);
            goalSummaryLabel.setText("Siram " + harvests + "/" + targets + " • Air " + snap.waterRemaining() + "/" + targets);
        }
        Status st = view.status();
        if (st == Status.ERROR) {
            if (errorLine == 0) {
                errorLine = parseErrorLine(view.message());
                errorSource = editor.getText();
            }
        } else {
            errorLine = 0;
            errorSource = null;
        }
        updateStatusBadge(st, view.completed());
        updateMissionMapCard(st, view.completed(), harvests, actions, maxActions);

        String currentPuzzleTag = "P" + view.puzzle().number();
        if (st == Status.SUCCESS) {
            if (!scoreBackend.isLoggedIn()) {
                backendStatusLabel.setText("Puzzle " + currentPuzzleTag + " sukses. Masuk untuk menyimpan skornya.");
            } else if (scoreAttemptedGeneration != view.generation()) {
                saveCurrentScore(view);
            }
        }

        boolean loggedIn = scoreBackend.isLoggedIn();
        backendLoginButton.setDisabled(loggedIn);
        backendRegisterButton.setDisabled(loggedIn);
        backendLogoutButton.setDisabled(!loggedIn);
        backendUsernameField.setDisabled(loggedIn);
        backendPasswordField.setDisabled(loggedIn);

        boolean scoreCanBeSaved = st == Status.SUCCESS && loggedIn;
        saveScoreButton.setVisible(scoreCanBeSaved);
        saveScoreButtonCell.height(scoreCanBeSaved ? 30f : 0f).padTop(scoreCanBeSaved ? 4f : 0f);
        saveScoreButton.setDisabled(!scoreCanBeSaved || scoreSavedGeneration == view.generation());
        saveScoreButton.setText(scoreSavedGeneration == view.generation()
                ? "Skor " + currentPuzzleTag + " tersimpan"
                : "Coba simpan skor " + currentPuzzleTag + " lagi");

        runButton.setDisabled(!view.canRun());
        stopButton.setDisabled(!view.canStop());
        runButton.getColor().a = view.canRun() ? 1f : 0.45f;
        stopButton.getColor().a = view.canStop() ? 1f : 0.45f;

        boolean hasOutput = view.output() != null && !view.output().isBlank();
        boolean hasNotableState = st != Status.READY;
        boolean showLog = logManualExpanded || hasOutput || hasNotableState;

        logToggleBtn.setText(showLog ? "Log [-]" : (hasOutput || view.completed() ? "Log •" : "Log [+]"));

        if (!showLog) {
            consoleBox.setVisible(false);
            consoleBoxCell.height(0f);
        } else {
            consoleBox.setVisible(true);
            float baseH = Math.max(96f, Math.min(140f, terminal.getHeight() * 0.28f));
            float boxH = st == Status.SUCCESS ? Math.max(114f, baseH) : baseH;
            consoleBoxCell.height(boxH);
        }

        String title;
        String hint;
        switch (st) {
            case PREPARING -> {
                consoleBox.setBackground(consoleNormalBg);
                consoleTitleLabel.setColor(COL_CYAN);
                title = "Menyiapkan Python bundel...";
                hint = "Tunggu sebentar, runtime sedang dijalankan.";
            }
            case RUNNING -> {
                consoleBox.setBackground(consoleNormalBg);
                consoleTitleLabel.setColor(COL_CYAN);
                title = "Menjalankan kode Python...";
                hint = "Klik Stop bila loop terlalu lama.";
            }
            case REPLAYING -> {
                consoleBox.setBackground(consoleNormalBg);
                consoleTitleLabel.setColor(COL_CYAN);
                title = "Memutar aksi rover secara halus...";
                hint = watering ? "Skenario " + view.scenarioNumber() + "/" + view.scenarioCount() + ": amati petak kering menjadi lembap. Lulus " + view.scenariosPassed() + "/" + view.scenarioCount() + "." : "Amati rover bergerak dan memanen di Bio-Dome kanan.";
            }
            case SUCCESS -> {
                consoleBox.setBackground(consoleSuccessBg);
                consoleTitleLabel.setColor(COL_EMERALD);
                title = "Sukses! " + harvests + "/" + targets + " tanaman dipanen (" + actions + "/" + maxActions + " aksi).";
                int totalActs = watering ? view.totalActions() : actions;
                int stars = view.puzzle().efficiencyStars(totalActs);
                String rating = "Efisiensi " + stars + "/3" + (stars == 3 ? " (optimal)"
                    : ", optimal " + view.puzzle().referenceActions() + " aksi");
                hint = "Pencapaian sesi tercatat. " + rating + ". Skor " + currentPuzzleTag + " dikirim otomatis jika kamu sudah login.";
                if (watering) {
                    title = "Sukses! " + view.scenariosPassed() + "/" + view.scenarioCount() + " skenario lulus.";
                    hint = "Total " + view.totalActions() + " aksi dan " + view.totalWaterUsed() + " air. " + rating
                        + ". Skor " + currentPuzzleTag + " dikirim otomatis jika kamu sudah login.";
                }
            }
            case INCOMPLETE -> {
                consoleBox.setBackground(consoleWarnBg);
                consoleTitleLabel.setColor(COL_AMBER);
                title = view.puzzle().rejectsYoungHarvest() && snap.invalidHarvestCount() > 0
                    ? "Tidak lulus: mencoba panen tanaman muda." : "Target belum selesai (" + harvests + "/" + targets + " dipanen).";
                if (watering) title = "Belum lulus: " + view.scenarioId() + " (" + harvests + "/" + targets + " petak disiram).";
                hint = watering ? view.message() + " Gunakan needs_water() agar air tidak terbuang pada petak lembap." : view.puzzle() == PuzzleDefinition.THREE ? view.message() + " " + view.puzzle().instruction() : "Panen setiap tanaman dari x=0 sampai x=" + (targets - 1) + ". Buka [?] API untuk petunjuk bertahap.";
            }
            case LIMIT_EXCEEDED -> {
                consoleBox.setBackground(consoleWarnBg);
                consoleTitleLabel.setColor(COL_AMBER);
                title = "Batas aksi terlampaui (" + actions + "/" + maxActions + ").";
                hint = "Kurangi langkah gerak/aksi agar <= " + maxActions + " aksi per skenario.";
            }
            case ERROR -> {
                consoleBox.setBackground(consoleErrorBg);
                consoleTitleLabel.setColor(COL_CORAL);
                title = "Terjadi Error pada Script Python";
                hint = view.message();
            }
            case TIMEOUT -> {
                consoleBox.setBackground(consoleErrorBg);
                consoleTitleLabel.setColor(COL_CORAL);
                title = "Waktu Eksekusi Habis (Timeout)";
                hint = view.message();
            }
            case STOPPED -> {
                consoleBox.setBackground(consoleWarnBg);
                consoleTitleLabel.setColor(COL_AMBER);
                title = "Eksekusi Dihentikan";
                hint = "Draf kode Anda tetap aman untuk diedit ulang.";
            }
            default -> {
                consoleBox.setBackground(consoleNormalBg);
                consoleTitleLabel.setColor(COL_CYAN);
                title = "Log Percobaan";
                hint = view.message();
            }
        }

        consoleTitleLabel.setText(title);
        String detailText = hasOutput ? hint + "\n" + view.output().stripTrailing() : hint;
        consoleDetailLabel.setText(detailText);
        consoleDetailLabel.setColor(st == Status.ERROR || st == Status.TIMEOUT ? COL_CORAL : COL_TEXT_SECONDARY);

        boolean showSuccessActions = st == Status.SUCCESS;
        successSummaryRow.setVisible(showSuccessActions);
        successSummaryRowCell.height(showSuccessActions ? 32f : 0f).padTop(showSuccessActions ? 4f : 0f);
        int summaryActs = watering ? view.totalActions() : actions;
        String starText = st == Status.SUCCESS ? "  [" + "*".repeat(view.puzzle().efficiencyStars(summaryActs))
            + "-".repeat(3 - view.puzzle().efficiencyStars(summaryActs)) + "]" : "";
        successSummaryLabel.setText((watering ? view.totalActions() + " aksi • " + view.totalWaterUsed() + " air"
            : harvests + " dipanen • " + actions + " aksi") + starText);
    }

    private void updateStatusBadge(Status st, boolean completed) {
        switch (st) {
            case PREPARING, RUNNING, REPLAYING -> {
                goalStatusLabel.setText("JALAN");
                goalStatusLabel.setColor(COL_CYAN);
            }
            case SUCCESS -> {
                goalStatusLabel.setText("SELESAI");
                goalStatusLabel.setColor(COL_EMERALD);
            }
            case ERROR, TIMEOUT -> {
                goalStatusLabel.setText("ERROR");
                goalStatusLabel.setColor(COL_CORAL);
            }
            case INCOMPLETE, LIMIT_EXCEEDED, STOPPED -> {
                goalStatusLabel.setText("CEK");
                goalStatusLabel.setColor(COL_AMBER);
            }
            default -> {
                goalStatusLabel.setText(completed ? "LULUS" : "SIAP");
                goalStatusLabel.setColor(completed ? COL_EMERALD : COL_TEXT_PRIMARY);
            }
        }
    }

    private void updateMissionMapCard(Status st, boolean completed, int harvests, int actions, int maxActions) {
        completed = coordinator.isCompleted(PuzzleDefinition.ONE);
        boolean running = coordinator.view().puzzle() == PuzzleDefinition.ONE && (st == Status.PREPARING || st == Status.RUNNING || st == Status.REPLAYING);
        if (completed) {
            p1MissionCard.setBackground(cardEmeraldBg);
            p1MissionStatusLabel.setStyle(emeraldStyle);
            p1MissionStatusLabel.setText("P1 • SELESAI (SESI)");
            p1MissionDetailLabel.setText("Dua tanaman dipanen. Pencapaian P1 tersimpan selama sesi.");
        } else if (running) {
            p1MissionCard.setBackground(cardAmberBg);
            p1MissionStatusLabel.setStyle(amberStyle);
            p1MissionStatusLabel.setText("P1 • SEDANG DIJALANKAN");
            p1MissionDetailLabel.setText("Simulasi rover berjalan (" + actions + "/" + maxActions + " aksi).");
        } else {
            p1MissionCard.setBackground(cardCyanBg);
            p1MissionStatusLabel.setStyle(cyanStyle);
            p1MissionStatusLabel.setText("P1 • TERSEDIA");
            p1MissionDetailLabel.setText("Klik Rover di Bio-Dome Timur untuk memulai puzzle.");
        }
    }

    /** Parses the "Baris N: ..." prefix added by PythonRuntime; 0 when absent. */
    static int parseErrorLine(String message) {
        if (message == null || !message.startsWith("Baris ")) return 0;
        int i = 6, n = 0;
        while (i < message.length() && Character.isDigit(message.charAt(i)) && n < 100000) {
            n = n * 10 + (message.charAt(i) - '0');
            i++;
        }
        return i > 6 ? n : 0;
    }

    private void updateVisibleEditorGutter() {
        int totalLines = Math.max(1, editor.getLines());
        int showing = Math.max(1, editor.getLinesShowing());
        int firstLine = Math.max(0, Math.min(totalLines - 1, editor.getFirstLineShowing()));
        int endLine = Math.min(totalLines, firstLine + showing);

        StringBuilder sb = new StringBuilder();
        boolean markError = errorLine > 0 && errorSource != null && errorSource.equals(editor.getText());
        for (int i = firstLine + 1; i <= endLine; i++) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(markError && i == errorLine ? "!" + i : String.valueOf(i));
        }
        lineNumbersLabel.setText(sb.toString());
        editorHeaderRangeLabel.setText("Baris " + (firstLine + 1) + "-" + endLine + " / " + totalLines);
    }

    private void refreshSettingsLabels() {
        reducedMotionBtn.setText("Kurangi Animasi Kamera & Partikel: " + (reducedMotion ? "AKTIF" : "MATI"));
        soundBtn.setText("Efek Suara: " + (SoundBank.isMuted() ? "MATI" : "AKTIF"));
        highContrastBtn.setText("Bingkai Fokus Kontras Tinggi: " + (highContrastFocus ? "AKTIF" : "STANDAR"));
        previewVisualBtn.setText("Preview Visual Outpost Pulih (Kosmetik): " + (outpostRestored ? "AKTIF" : "MATI"));
    }

    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        clampTerminalWindow();
        clampWindow(inspection);
        clampWindow(helpDrawer);
        clampWindow(fieldLogWindow);
        clampWindow(missionMapWindow);
        clampWindow(settingsWindow);
        positionHelpDrawerNextToTerminal();
    }

    public void draw(float delta) {
        stage.getViewport().apply();
        clampTerminalWindow();
        positionHelpDrawerNextToTerminal();
        editorPanel.setBackground(stage.getKeyboardFocus() == editor
            ? (highContrastFocus ? editorFocusHighBg : editorFocusStdBg)
            : editorNormalBg);
        updateVisibleEditorGutter();
        stage.act(Math.min(delta, 0.1f));
        stage.draw();
    }

    private void clampTerminalWindow() {
        float sw = stage.getViewport().getWorldWidth();
        float sh = stage.getViewport().getWorldHeight();
        float maxW = Math.max(TERMINAL_MIN_W, sw - 24f);
        float maxH = Math.max(TERMINAL_MIN_H, sh - 76f);
        float w = Math.max(TERMINAL_MIN_W, Math.min(maxW, terminal.getWidth()));
        float h = Math.max(TERMINAL_MIN_H, Math.min(maxH, terminal.getHeight()));
        if (Math.abs(w - terminal.getWidth()) > 0.5f || Math.abs(h - terminal.getHeight()) > 0.5f) {
            terminal.setSize(w, h);
        }
        float x = Math.max(10f, Math.min(sw - w - 10f, terminal.getX()));
        float y = Math.max(44f, Math.min(sh - h - 42f, terminal.getY()));
        terminal.setPosition(x, y);
    }

    private void positionHelpDrawerNextToTerminal() {
        if (!helpDrawer.isVisible()) return;
        float sw = stage.getViewport().getWorldWidth();
        float rightX = terminal.getRight() + 10f;
        float targetX = (rightX + helpDrawer.getWidth() <= sw - 10f)
            ? rightX
            : Math.max(10f, terminal.getX() - helpDrawer.getWidth() - 10f);
        helpDrawer.setPosition(targetX, terminal.getTop() - helpDrawer.getHeight());
        clampWindow(helpDrawer);
    }

    private void centerWindow(Window w) {
        float sw = stage.getViewport().getWorldWidth();
        float sh = stage.getViewport().getWorldHeight();
        w.setPosition(Math.round((sw - w.getWidth()) * 0.5f), Math.round((sh - w.getHeight()) * 0.5f));
        clampWindow(w);
    }

    private void clampWindow(Window w) {
        float sw = stage.getViewport().getWorldWidth();
        float sh = stage.getViewport().getWorldHeight();
        w.setPosition(
            Math.max(8f, Math.min(sw - w.getWidth() - 8f, w.getX())),
            Math.max(8f, Math.min(sh - w.getHeight() - 8f, w.getY()))
        );
    }

    private Window createBaseWindow(String title, WindowStyle style, float width, float height) {
        Window w = new Window(title, style);
        w.setVisible(false);
        w.setMovable(true);
        w.setKeepWithinStage(false);
        w.setSize(width, height);
        w.pad(36f, 10f, 10f, 10f);
        return w;
    }

    private Label wrapLabel(String text, LabelStyle style) {
        Label label = new Label(text, style);
        label.setWrap(true);
        return label;
    }

    private static ChangeListener onAction(Runnable action) {
        return onAction(SoundBank.Sfx.CLICK, action);
    }

    private static ChangeListener onAction(SoundBank.Sfx sfx, Runnable action) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (sfx != null) SoundBank.play(sfx);
                action.run();
            }
        };
    }

    private BitmapFont loadBitmapFont(String fntPath, String pngPath, float scale, boolean integerPos) {
        BitmapFont font = new BitmapFont(
            Gdx.files.internal(fntPath),
            new TextureRegion(loadUiTexture(pngPath)),
            false
        );
        font.setUseIntegerPositions(integerPos);
        font.getData().setScale(scale);
        ownedFonts.add(font);
        return font;
    }

    private Texture loadUiTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), true);
        texture.setFilter(TextureFilter.MipMapLinearLinear, TextureFilter.Linear);
        ownedTextures.add(texture);
        return texture;
    }

    private TextureRegion[][] loadPixelSheet(String path, int tileW, int tileH) {
        var handle = Gdx.files.internal(path);
        if (!handle.exists()) handle = Gdx.files.local("assets/" + path);
        if (!handle.exists()) return null;
        Texture texture = new Texture(handle, false);
        texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        ownedTextures.add(texture);
        return TextureRegion.split(texture, tileW, tileH);
    }

    private Drawable makeSolidColor(Color color, int w, int h) {
        Pixmap pixmap = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        ownedTextures.add(texture);
        return new TextureRegionDrawable(new TextureRegion(texture));
    }

    private TextButtonStyle makeButtonStyle(
        BitmapFont font, Color fontCol, Color upFill, Color overFill, Color downFill,
        Color upBorder, Color focusBorder, int radius
    ) {
        TextButtonStyle style = new TextButtonStyle();
        style.font = font;
        style.fontColor = fontCol;
        style.overFontColor = fontCol;
        style.downFontColor = fontCol;
        style.up = makeRoundedBox(radius * 2 + 12, radius, upFill, upBorder, 1.5f);
        style.over = makeRoundedBox(radius * 2 + 12, radius, overFill, focusBorder, 1.8f);
        style.down = makeRoundedBox(radius * 2 + 12, radius, downFill, focusBorder, 2.0f);
        style.focused = style.over;
        return style;
    }

    /** 3x supersampled SDF anti-aliased rounded rectangle NinePatch (zero jagged boxy edges on resize!). */
    private Drawable makeRoundedBox(int logicalMinSize, int logicalRadius, Color fill, Color border, float borderWidth) {
        int scale = 3;
        int minSize = Math.max(logicalRadius * 2 + 8, logicalMinSize);
        int size = minSize * scale;
        float radius = logicalRadius * scale;
        float bw = borderWidth * scale;

        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        paintSignedRoundedRect(pm, size, size, radius, bw, fill, border, 0, null);
        Texture tex = new Texture(pm, true);
        tex.setFilter(TextureFilter.MipMapLinearLinear, TextureFilter.Linear);
        pm.dispose();
        ownedTextures.add(tex);

        int split = Math.min(size / 2 - 2, (int) Math.ceil(radius + bw) + 2);
        NinePatch patch = new NinePatch(tex, split, split, split, split);
        patch.scale(1f / scale, 1f / scale);
        return new NinePatchDrawable(patch);
    }

    private Drawable makeRoundedWindow(Color fill, Color border, int logicalRadius, int logicalHeaderH) {
        int scale = 3;
        int radius = logicalRadius * scale;
        int headerH = logicalHeaderH * scale;
        int w = (logicalRadius * 2 + 16) * scale;
        int h = headerH + (logicalRadius + 16) * scale;
        float bw = 1.6f * scale;

        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color headerTint = new Color(
            Math.min(1f, fill.r + 0.04f),
            Math.min(1f, fill.g + 0.06f),
            Math.min(1f, fill.b + 0.10f),
            Math.min(1f, fill.a + 0.05f)
        );
        paintSignedRoundedRect(pm, w, h, radius, bw, fill, border, headerH, headerTint);
        Texture tex = new Texture(pm, true);
        tex.setFilter(TextureFilter.MipMapLinearLinear, TextureFilter.Linear);
        pm.dispose();
        ownedTextures.add(tex);

        int sideSplit = radius + 6;
        int bottomSplit = radius + 6;
        int topSplit = headerH + 6;
        NinePatch patch = new NinePatch(tex, sideSplit, sideSplit, topSplit, bottomSplit);
        patch.scale(1f / scale, 1f / scale);
        return new NinePatchDrawable(patch);
    }

    private static void paintSignedRoundedRect(
        Pixmap pm, int w, int h, float radius, float borderWidth,
        Color fill, Color border, int headerHeight, Color headerTint
    ) {
        float halfW = (w - 2f) * 0.5f;
        float halfH = (h - 2f) * 0.5f;
        float cx = w * 0.5f - 0.5f;
        float cy = h * 0.5f - 0.5f;
        float r = Math.min(radius, Math.min(halfW, halfH));
        float innerW = halfW - r;
        float innerH = halfH - r;

        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                float dx = Math.abs(px - cx) - innerW;
                float dy = Math.abs(py - cy) - innerH;
                float dist = (float) Math.hypot(Math.max(dx, 0f), Math.max(dy, 0f)) + Math.min(Math.max(dx, dy), 0f) - r;

                float edgeCoverage = clamp01(0.6f - dist);
                if (edgeCoverage <= 0f) {
                    pm.drawPixel(px, py, 0);
                    continue;
                }
                float borderBlend = borderWidth > 0f ? clamp01((dist + borderWidth + 0.5f) / 1.4f) : 0f;
                Color baseFill = (headerHeight > 0 && py < headerHeight && headerTint != null) ? headerTint : fill;
                if (headerHeight > 0 && Math.abs(py - headerHeight) <= 1.2f && dist < -borderWidth) {
                    baseFill = border;
                }

                float outR = baseFill.r + (border.r - baseFill.r) * borderBlend;
                float outG = baseFill.g + (border.g - baseFill.g) * borderBlend;
                float outB = baseFill.b + (border.b - baseFill.b) * borderBlend;
                float outA = (baseFill.a + (border.a - baseFill.a) * borderBlend) * edgeCoverage;
                pm.drawPixel(px, py, Color.rgba8888(outR, outG, outB, outA));
            }
        }
    }

    private Drawable makeResizeGripDrawable() {
        int s = 28;
        Pixmap pm = new Pixmap(s, s, Pixmap.Format.RGBA8888);
        pm.setColor(new Color(COL_CYAN.r, COL_CYAN.g, COL_CYAN.b, 0.78f));
        for (int k = 0; k < 3; k++) {
            int offset = 4 + k * 7;
            pm.drawLine(offset, s - 4, s - 4, offset);
            pm.drawLine(offset + 1, s - 4, s - 4, offset + 1);
        }
        Texture tex = new Texture(pm);
        tex.setFilter(TextureFilter.Linear, TextureFilter.Linear);
        pm.dispose();
        ownedTextures.add(tex);
        return new TextureRegionDrawable(new TextureRegion(tex));
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    @Override
    public void dispose() {
        stage.dispose();
        skin.dispose();
        for (BitmapFont bf : ownedFonts) {
            bf.dispose();
        }
        ownedFonts.clear();
        for (Texture texture : ownedTextures) {
            texture.dispose();
        }
        ownedTextures.clear();
    }
}
