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
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.ui.TooltipManager;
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
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Mars Outpost HUD & coding workspace:
 * - ExtendViewport(960, 600) with floating pill HUDs (no rigid edge-to-edge black bars)
 * - Pixel Mars windows with rounded HUD pills
 * - Separate Code, Mission and Output windows ({@link MarsWindow}) opened via Rover click or [E] nearby,
 *   with a bottom dock to bring them back
 */
public final class HabitatUi implements Disposable {
    private static final Color COL_TEXT_PRIMARY = Color.valueOf("F8FAFC");
    private static final Color COL_TEXT_SECONDARY = Color.valueOf("CBD5E1");
    private static final Color COL_TEXT_MUTED = Color.valueOf("94A3B8");
    private static final Color COL_CYAN = Color.valueOf("38BDF8");
    private static final Color COL_AMBER = Color.valueOf("F59E0B");
    private static final Color COL_EMERALD = Color.valueOf("34D399");
    private static final Color COL_CORAL = Color.valueOf("F87171");
    private static final Color COL_RUST = Color.valueOf("D9642B");

    public static final float TERMINAL_MIN_W = 260f;
    public static final float TERMINAL_MIN_H = 150f;
    /** Seconds the "+1" message stays on the rescue bar after a puzzle is finished. */
    private static final float RESCUE_FLASH_SECONDS = 2.5f;

    private Label rescueLabel;
    // Terminal text size: the editor and the Mission and Output windows share one adjustable size.
    private BitmapFont termFont;
    private BitmapFont termBoldFont;
    private Cell<Label> lineNumbersCell;
    private final List<Label> termLabels = new ArrayList<>();
    private Label codeFontLabel;
    private TextButton fontSmallerBtn, fontLargerBtn, fontResetBtn;
    private long lastFontWheelNanos;
    private RescueBar rescueBar;
    private int rescueDone = -1;
    private float rescueFlash;

    private static boolean outpostRestored = false;
    private static boolean reducedMotion = false;
    private static boolean highContrastFocus = true;
    private static int codeFontPercent = CodeFontSize.DEFAULT;
    /** Where the settings are kept; checks point it at their own file so they never touch the player's. */
    static String settingsPrefsName = "mars-reboot-settings";

    public static boolean isOutpostRestored() { return outpostRestored; }
    public static boolean isReducedMotion() { return reducedMotion; }
    public static boolean isHighContrastFocus() { return highContrastFocus; }
    /** Terminal font size in percent of the original (50-160); saved with the other settings. */
    public static int codeFontPercent() { return codeFontPercent; }
    public static void setOutpostRestored(boolean restored) { outpostRestored = restored; saveSettings(); }
    public static void setReducedMotion(boolean enabled) { reducedMotion = enabled; saveSettings(); }
    public static void setHighContrastFocus(boolean enabled) { highContrastFocus = enabled; saveSettings(); }

    public static void loadSettings() {
        Preferences saved = Gdx.app.getPreferences(settingsPrefsName);
        outpostRestored = saved.getBoolean("outpostRestored", false);
        reducedMotion = saved.getBoolean("reducedMotion", false);
        highContrastFocus = saved.getBoolean("highContrastFocus", true);
        codeFontPercent = CodeFontSize.clamp(saved.getInteger("codeFontPercent", CodeFontSize.DEFAULT));
    }

    private static void saveSettings() {
        if (Gdx.app == null) return;
        Preferences saved = Gdx.app.getPreferences(settingsPrefsName);
        saved.putBoolean("outpostRestored", outpostRestored);
        saved.putBoolean("reducedMotion", reducedMotion);
        saved.putBoolean("highContrastFocus", highContrastFocus);
        saved.putInteger("codeFontPercent", codeFontPercent);
        saved.flush();
    }

    private static final float WINDOW_MARGIN = 14f, DOCK_SPACE = 52f, HUD_SPACE = 48f;
    private static final float HINT_SECONDS = 8f;
    private static final float LINE_HOLD_SECONDS = 0.35f;

    private static final String[] ICON_PLAY = {
        "##......", "####....", "######..", "########", "########", "######..", "####....", "##......"};
    private static final String[] ICON_STOP = {
        "........", ".######.", ".######.", ".######.", ".######.", ".######.", ".######.", "........"};
    private static final String[] ICON_RESET = {
        "..####.#", ".#....##", "#....###", "#.......", "#......#", "#......#", ".#....#.", "..####.."};
    private static final String[] ICON_MINIMIZE = {
        "........", "........", "........", "........", "........", "########", "########", "........"};
    private static final String[] ICON_CLOSE = {
        "##....##", "###..###", ".######.", "..####..", "..####..", ".######.", "###..###", "##....##"};

    public enum AuxOverlay { NONE, FIELD_LOG, MISSION_MAP, SETTINGS }

    private final HabitatWorld world;
    private final RunCoordinator coordinator;
    private final LocalProgressStore progressStore;
    /** One tab per puzzle; main puzzles on the first row, bonus puzzles on the second. */
    private final java.util.EnumMap<PuzzleDefinition, TextButton> puzzleTabs = new java.util.EnumMap<>(PuzzleDefinition.class);
    /** Mission-map status line of every bonus puzzle, in enum order. */
    private final java.util.EnumMap<PuzzleDefinition, Label> bonusMissionLabels = new java.util.EnumMap<>(PuzzleDefinition.class);
    private Label p2MissionStatusLabel, p3MissionStatusLabel, p4MissionStatusLabel, p5MissionStatusLabel, puzzleHintLabel;
    private final java.util.Map<PuzzleDefinition,String> drafts = new java.util.EnumMap<>(PuzzleDefinition.class);
    private TextButton storyBtn;
    private Runnable storyReplay = () -> {};
    private com.badlogic.gdx.scenes.scene2d.Actor focusBeforeDialogue;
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
    private final Label puzzleStats;
    private final Label goalSummaryLabel;
    private final Label goalStatusLabel;
    private final Label missionTitleLabel;
    private final Label missionLimitsLabel;
    private final Label missionApiLabel;
    private final Label inspectIntroLabel;
    private final Label inspectLimitsLabel;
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
    private final Table editorPanel;
    private final Table bottomPromptBox;
    private final Table dock;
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
    private final TextButton refreshLeaderboardButton;
    private final TextButton saveScoreButton;
    private final Cell<TextButton> saveScoreButtonCell;
    private final LabelStyle cyanStyle;
    private final LabelStyle emeraldStyle;
    private final LabelStyle amberStyle;
    private final ScoreBackendClient scoreBackend;
    private final ExecutorService backendWorker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "mars-habitat-backend");
        t.setDaemon(true);
        return t;
    });
    private final ConcurrentLinkedQueue<Runnable> pendingUiUpdates = new ConcurrentLinkedQueue<>();
    private volatile boolean disposed;
    private boolean backendAccountBusy;
    private long scoreBoardRequestSeq;
    private long bestScoreRequestSeq;
    private long scoreSavingGeneration = -1;
    private PuzzleDefinition selectedScorePuzzle = PuzzleDefinition.ONE;

    // Reflection fields inspected by desktop smoke tests
    private final Window inspection;
    private final MarsWindow terminal;
    private final PythonCodeArea editor;

    private final MarsWindow missionWindow;
    private final MarsWindow outputWindow;
    private final Window fieldLogWindow;
    private final Window missionMapWindow;
    private final Window settingsWindow;
    private final Table emoteMenu;
    private final Vector3 emoteWorldTmp = new Vector3();
    private final Vector2 emoteStageTmp = new Vector2();
    private final ExitConfirmationDialog exitDialog;
    /** Shown by the HUD Keluar button when the game set a return-to-title action. */
    private ExitConfirmationDialog titleDialog;
    private Runnable returnToTitleAction;

    private final Button runButton;
    private final Button stopButton;
    private final Button resetButton;
    private final TextButton retryButton;
    private final TextButton returnHabitatButton;

    private HabitatWorld.Mode shown;
    private AuxOverlay activeOverlay = AuxOverlay.NONE;
    private RunCoordinator.View shownPuzzle;
    private long scoreAttemptedGeneration = -1;
    private long progressSavedGeneration = -1;
    private long scoreSavedGeneration = -1;
    private long scoreSubmissionGeneration = -1;
    private String scoreSubmissionId;
    private Runnable resetViewAction = () -> { };
    private boolean workspacePlaced;
    private boolean outputPending;
    private float exploreHintTime = HINT_SECONDS;
    private String runSource = "";
    private float lineHoldTime;

    public HabitatUi(HabitatWorld world, RunCoordinator coordinator) {
        this(world, coordinator, new ScoreBackendClient(), LocalProgressStore.disabled());
    }

    public HabitatUi(HabitatWorld world, RunCoordinator coordinator, ScoreBackendClient scoreBackend) {
        this(world, coordinator, scoreBackend, LocalProgressStore.disabled());
    }

    public HabitatUi(HabitatWorld world, RunCoordinator coordinator, ScoreBackendClient scoreBackend,
                     LocalProgressStore progressStore) {
        this.world = world;
        this.coordinator = coordinator;
        this.scoreBackend = scoreBackend;
        this.progressStore = progressStore == null ? LocalProgressStore.disabled() : progressStore;
        loadSettings();

        // Clear ~18 UI-unit body typography + 15 UI-unit top/bottom pills
        TooltipManager.getInstance().initialTime = 0.4f;
        uiFont = loadBitmapFont("ui/ui_sans.fnt", "ui/ui_sans.png", 0.50f, false);
        uiBoldFont = loadBitmapFont("ui/ui_sans_bold.fnt", "ui/ui_sans_bold.png", 0.50f, false);
        monoFont = loadBitmapFont("ui/ui_mono.fnt", "ui/ui_mono.png", CodeFontSize.scale(codeFontPercent), false);
        termFont = sharedTextureFont("ui/ui_sans.fnt", uiFont);
        termBoldFont = sharedTextureFont("ui/ui_sans_bold.fnt", uiBoldFont);
        // Every column has the same width, so separately drawn color tokens stay aligned.
        StringBuilder ascii = new StringBuilder();
        for (char c = 32; c < 127; c++) ascii.append(c);
        monoFont.setFixedWidthGlyphs(ascii);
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
        LabelStyle consoleTitleStyle = new LabelStyle(uiBoldFont, Color.WHITE);
        LabelStyle termBodyStyle = new LabelStyle(termFont, COL_TEXT_PRIMARY);
        LabelStyle termMutedStyle = new LabelStyle(termFont, COL_TEXT_SECONDARY);
        LabelStyle termAmberStyle = new LabelStyle(termBoldFont, COL_AMBER);
        LabelStyle termCyanStyle = new LabelStyle(termBoldFont, COL_CYAN);
        LabelStyle termEmeraldStyle = new LabelStyle(termBoldFont, COL_EMERALD);
        LabelStyle termTitleStyle = new LabelStyle(termBoldFont, Color.WHITE);

        Drawable topPillBg = makeRoundedBox(28, 12, Color.valueOf("091220E6"), Color.valueOf("334155"), 1.5f);
        promptIdleBg = makeRoundedBox(28, 14, Color.valueOf("091220E0"), Color.valueOf("334155"), 1.5f);
        promptNearBg = makeRoundedBox(28, 14, Color.valueOf("071D2EEB"), COL_CYAN, 1.8f);
        promptModalBg = makeRoundedBox(28, 14, Color.valueOf("21150CEB"), COL_AMBER, 1.8f);

        cardNeutralBg = makeRoundedBox(26, 11, Color.valueOf("0E1828EB"), Color.valueOf("334155"), 1.5f);
        cardCyanBg = makeRoundedBox(26, 11, Color.valueOf("081C2EEB"), COL_CYAN, 1.6f);
        cardEmeraldBg = makeRoundedBox(26, 11, Color.valueOf("06221BE8"), COL_EMERALD, 1.6f);
        cardAmberBg = makeRoundedBox(26, 11, Color.valueOf("22170BE8"), COL_AMBER, 1.6f);

        editorNormalBg = makePixelBox(Color.valueOf("070F1CF2"), Color.valueOf("283A52"));
        editorFocusStdBg = makePixelBox(Color.valueOf("07101DF4"), COL_CYAN);
        editorFocusHighBg = makePixelBox(Color.valueOf("091527F6"), Color.valueOf("7DD3FC"));

        consoleNormalBg = makePixelBox(Color.valueOf("08121FED"), Color.valueOf("334155"));
        consoleSuccessBg = makePixelBox(Color.valueOf("06211AEE"), COL_EMERALD);
        consoleErrorBg = makePixelBox(Color.valueOf("220B10EE"), COL_CORAL);
        consoleWarnBg = makePixelBox(Color.valueOf("211509EE"), COL_AMBER);

        WindowStyle glassWindowStyle = new WindowStyle(
            uiBoldFont, COL_TEXT_PRIMARY,
            makePixelWindow(Color.valueOf("101A2BF5"), COL_RUST, true)
        );
        WindowStyle warmWindowStyle = new WindowStyle(
            uiBoldFont, COL_TEXT_PRIMARY,
            makePixelWindow(Color.valueOf("101A2BF5"), COL_AMBER, true)
        );
        Drawable minimizedWindowBg = makePixelWindow(Color.valueOf("101A2BF5"), COL_RUST, false);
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
        scrollStyle.vScroll = makeSolidColor(new Color(0.18f, 0.25f, 0.36f, 0.45f), 6, 16);
        scrollStyle.vScrollKnob = makeSolidColor(Color.valueOf("8A99B0"), 6, 16);

        // --- Floating HUD Pills (Top & Bottom; world remains breathable!) ---
        Table root = new Table();
        root.setFillParent(true);
        root.top().left();
        stage.addActor(root);

        Table topLeftPill = new Table();
        topLeftPill.setBackground(topPillBg);
        topLeftPill.pad(6f, 14f, 6f, 14f);
        puzzleStats = new Label("P1 | Panen 0/2 | Aksi 0/6", hudBoldStyle);
        topLeftPill.add(puzzleStats);

        // Rescue ship bar: grows with every finished puzzle (RescueProgress).
        Table rescuePill = new Table();
        rescuePill.setBackground(topPillBg);
        rescuePill.pad(5f, 14f, 7f, 14f);
        rescueLabel = new Label("KAPAL PENYELAMAT", hudBoldStyle);
        rescueLabel.setName("rescueLabel");
        rescueLabel.setColor(COL_CYAN);
        rescueBar = new RescueBar(
            makeRoundedBox(6, 2, Color.valueOf("1E293B"), Color.valueOf("334155"), 1f),
            makeRoundedBox(6, 2, COL_CYAN, COL_CYAN, 0f),
            makeRoundedBox(6, 2, COL_EMERALD, COL_EMERALD, 0f));
        rescuePill.add(rescueLabel).left().row();
        rescuePill.add(rescueBar).growX().height(7f).padTop(4f);

        Table topLeftColumn = new Table();
        topLeftColumn.add(topLeftPill).left().row();
        topLeftColumn.add(rescuePill).left().padTop(6f);

        Table topRightBar = new Table();
        topRightBar.defaults().space(6f);
        TextButton missionBtn = new TextButton("[M] Misi", hudPillBtnStyle);
        missionBtn.addListener(onAction(null, () -> toggleAuxOverlay(AuxOverlay.MISSION_MAP)));
        TextButton logBtn = new TextButton("[J] Log", hudPillBtnStyle);
        logBtn.addListener(onAction(null, () -> toggleAuxOverlay(AuxOverlay.FIELD_LOG)));
        TextButton settingsBtn = new TextButton("[O] Setelan", hudPillBtnStyle);
        settingsBtn.addListener(onAction(null, () -> toggleAuxOverlay(AuxOverlay.SETTINGS)));
        TextButton exitBtn = new TextButton("Keluar", hudExitButtonStyle);
        exitBtn.addListener(onAction(this::showLeaveConfirmation));

        topRightBar.add(logBtn).height(28f);
        topRightBar.add(missionBtn).height(28f);
        topRightBar.add(settingsBtn).height(28f);
        topRightBar.add(exitBtn).height(28f);

        Table topRow = new Table();
        topRow.pad(10f, 14f, 0f, 14f);
        topRow.add(topLeftColumn).left().top().expandX();
        topRow.add(topRightBar).right().top();
        root.add(topRow).growX().row();
        root.add().expand().row();

        bottomPromptBox = new Table();
        bottomPromptBox.setBackground(promptIdleBg);
        bottomPromptBox.pad(7f, 18f, 7f, 18f);
        prompt = new Label("Jelajahi Outpost [WASD] • Klik Rover atau [E] saat dekat", hudStyle);
        bottomPromptBox.add(prompt);

        dock = new Table();
        dock.defaults().height(28f).space(6f);
        TextButton codeDockBtn = new TextButton("Kode", hudPillBtnStyle);
        codeDockBtn.setName("dockCode");
        codeDockBtn.addListener(onAction(this::showCodeWindow));
        TextButton missionDockBtn = new TextButton("Misi", hudPillBtnStyle);
        missionDockBtn.setName("dockMission");
        missionDockBtn.addListener(onAction(() -> toggleWorkspaceWindow(missionWindow())));
        TextButton outputDockBtn = new TextButton("Output", hudPillBtnStyle);
        outputDockBtn.setName("dockOutput");
        outputDockBtn.addListener(onAction(() -> toggleWorkspaceWindow(outputWindow())));
        dock.add(codeDockBtn);
        dock.add(missionDockBtn);
        dock.add(outputDockBtn);
        storyBtn = new TextButton("Cerita", hudPillBtnStyle);
        storyBtn.setName("puzzleStory");
        storyBtn.addListener(onAction(() -> storyReplay.run()));
        TextButton resetViewBtn = new TextButton("Reset view", hudPillBtnStyle);
        resetViewBtn.setName("resetView");
        resetViewBtn.addListener(onAction(() -> resetViewAction.run()));

        Table promptLayer = new Table();
        promptLayer.add(bottomPromptBox);
        Table dockLayer = new Table();
        dockLayer.add(dock);
        Table viewLayer = new Table();
        viewLayer.right().add(resetViewBtn).height(28f);
        Stack bottomRow = new Stack(promptLayer, dockLayer, viewLayer);
        root.add(bottomRow).growX().pad(0f, 14f, 10f, 14f);

        // --- 1. Panel Telemetri Inspection Modal ---
        inspection = createBaseWindow(" PANEL TELEMETRI BIO-DOME | P1", warmWindowStyle, 560f, 340f);
        inspection.setPosition(200f, 130f);

        Table inspectIntro = new Table();
        inspectIntro.setBackground(cardCyanBg);
        inspectIntro.pad(10f, 14f, 10f, 14f);
        inspectIntroLabel = wrapLabel("", boldStyle);
        inspectIntro.add(inspectIntroLabel)
            .growX().minWidth(0).left();
        inspection.add(inspectIntro).growX().minWidth(0).pad(4f, 10f, 8f, 10f).row();

        Table inspectBody = new Table();
        inspectBody.setBackground(cardNeutralBg);
        inspectBody.pad(12f, 14f, 12f, 14f);
        inspectLimitsLabel = wrapLabel("", bodyStyle);
        inspectBody.add(inspectLimitsLabel)
            .growX().minWidth(0).left().padBottom(6f).row();
        inspectBody.add(wrapLabel("• Cara Kerja: berjalan ke Bio-Dome Timur lalu klik langsung pada Rover untuk menulis kode Python.", mutedStyle))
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

        // --- 2. Code window: run controls in the title bar, editor below ---
        Button.ButtonStyle iconStyle = new Button.ButtonStyle();
        iconStyle.up = makePixelBox(Color.valueOf("2B3648"), Color.valueOf("56657C"));
        iconStyle.over = makePixelBox(Color.valueOf("3B4960"), COL_RUST);
        iconStyle.down = makePixelBox(Color.valueOf("1B2433"), COL_RUST);
        TextTooltip.TextTooltipStyle tooltipStyle = new TextTooltip.TextTooltipStyle(hudStyle, topPillBg);

        terminal = new MarsWindow("p1.py", glassWindowStyle, minimizedWindowBg, TERMINAL_MIN_W, TERMINAL_MIN_H);
        terminal.setName("roverTerminal");
        runButton = iconButton("runPuzzle", ICON_PLAY, COL_EMERALD, "Run", iconStyle, tooltipStyle, SoundBank.Sfx.RUN, this::runCode);
        stopButton = iconButton("stopPuzzle", ICON_STOP, COL_AMBER, "Stop", iconStyle, tooltipStyle, SoundBank.Sfx.STOP, () -> {
            coordinator.stop();
            focusEditor();
        });
        resetButton = iconButton("resetPuzzle", ICON_RESET, COL_TEXT_PRIMARY, "Reset percobaan", iconStyle, tooltipStyle,
            SoundBank.Sfx.STOP, this::resetAttempt);
        terminal.setTitleControls(
            new Actor[]{runButton, stopButton, resetButton},
            new Actor[]{
                iconButton("minimizeCode", ICON_MINIMIZE, COL_TEXT_PRIMARY, "Kecilkan / buka", iconStyle, tooltipStyle,
                    SoundBank.Sfx.CLICK, () -> {
                        if (terminal().isMinimized()) {
                            showCodeWindow();
                        } else {
                            terminal().setMinimized(true);
                            stage.setKeyboardFocus(null);
                        }
                    }),
                iconButton("roverTerminalClose", ICON_CLOSE, COL_CORAL, "Kembali ke habitat [Esc]", iconStyle, tooltipStyle,
                    null, world::closePanel)
            });

        editorPanel = new Table();
        editorPanel.setBackground(editorFocusHighBg);
        editorPanel.pad(6f, 6f, 6f, 8f);
        lineNumbersLabel = new Label("1", monoStyle);
        lineNumbersLabel.setAlignment(Align.topRight);
        TextFieldStyle codeStyle = new TextFieldStyle(editorStyle);
        codeStyle.background = null; // editorPanel draws one frame around both the line numbers and the code.
        editor = new PythonCodeArea(PuzzleDefinition.ONE.starter(), codeStyle,
            makeSolidColor(new Color(COL_RUST.r, COL_RUST.g, COL_RUST.b, 0.42f), 2, 2));
        editor.setName("puzzleEditor");
        editor.setFontStepHandler(this::changeTerminalFont);
        editor.setPrefRows(5);
        lineNumbersCell = editorPanel.add(lineNumbersLabel).width(CodeFontSize.gutterWidth(codeFontPercent)).top().padRight(8f);
        editorPanel.add(editor).grow().minSize(0f);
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
        terminal.body().add(editorPanel).grow().minSize(0f);

        // --- 3a. Mission window: puzzle tabs, goal, limits, functions and progressive hints ---
        missionWindow = new MarsWindow("MISI", glassWindowStyle, minimizedWindowBg, 270f, 170f);
        missionWindow.setName("missionWindow");
        missionWindow.setOpen(true);
        addWindowControls(missionWindow, "Mission", iconStyle, tooltipStyle);

        Table selector = new Table();
        selector.defaults().height(26f).growX().uniformX().minWidth(0f).space(2f);
        // Rows: P1-P5, P6-P9, then the bonus puzzles, so every tab stays readable.
        boolean bonusRow = false;
        for (PuzzleDefinition puzzle : PuzzleDefinition.values()) {
            if (puzzle == PuzzleDefinition.SIX) selector.row();
            if (puzzle.isBonus() && !bonusRow) {
                selector.row();
                bonusRow = true;
            }
            puzzleTabs.put(puzzle, puzzleTab(puzzle, hudPillBtnStyle, selector));
        }
        missionWindow.body().add(selector).growX().minWidth(0f).padBottom(8f).row();

        Table missionText = new Table();
        missionText.top().left().padLeft(4f).padRight(10f);
        missionText.defaults().growX().minWidth(0f).left();
        missionTitleLabel = wrapLabel("", termAmberStyle);
        goalStatusLabel = new Label("SIAP", termTitleStyle);
        Table missionHeader = new Table();
        missionHeader.add(missionTitleLabel).growX().minWidth(0f).left();
        missionHeader.add(goalStatusLabel).right().padLeft(8f);
        missionText.add(missionHeader).padBottom(6f).row();
        goalSummaryLabel = wrapLabel("", termMutedStyle);
        missionText.add(goalSummaryLabel).padBottom(8f).row();
        puzzleHintLabel = wrapLabel("", termBodyStyle);
        missionText.add(puzzleHintLabel).padBottom(8f).row();
        missionLimitsLabel = wrapLabel("", termMutedStyle);
        missionText.add(missionLimitsLabel).padBottom(8f).row();
        Label functionsHeader = new Label("Fungsi", termCyanStyle);
        missionText.add(functionsHeader).padBottom(6f).row();
        missionApiLabel = wrapLabel("", termMutedStyle);
        missionText.add(missionApiLabel).padBottom(10f).row();
        nextHintBtn = new TextButton("Petunjuk (1/3)", softBtnStyle);
        nextHintBtn.setName("nextHint");
        nextHintBtn.addListener(onAction(() -> {
            if (helpTier < PuzzleDefinition.HINT_TIERS) helpTier++;
        }));
        missionText.add(nextHintBtn).height(30f);
        ScrollPane missionScroll = new ScrollPane(missionText, scrollStyle);
        missionScroll.setName("missionScroll");
        missionScroll.setScrollingDisabled(true, false);
        missionScroll.setFadeScrollBars(false);
        missionScroll.setOverscroll(false, false);
        missionWindow.body().add(missionScroll).grow().minSize(0f);

        // --- 3b. Output window: result, print output and errors ---
        outputWindow = new MarsWindow("OUTPUT", glassWindowStyle, minimizedWindowBg, 270f, 130f);
        outputWindow.setName("outputWindow");
        addWindowControls(outputWindow, "Output", iconStyle, tooltipStyle);

        consoleBox = new Table();
        consoleBox.setClip(true);
        consoleBox.setBackground(consoleNormalBg);
        consoleBox.pad(7f, 10f, 7f, 10f);
        consoleTitleLabel = wrapLabel("Siap dijalankan", termTitleStyle);
        consoleBox.add(consoleTitleLabel).growX().minWidth(0).left().padBottom(3f).row();

        consoleDetailLabel = wrapLabel("", termMutedStyle);
        consoleDetailLabel.setAlignment(Align.topLeft);
        Table consoleText = new Table();
        consoleText.top().add(consoleDetailLabel).growX().minWidth(0f).pad(0f, 4f, 0f, 8f);
        consoleScroll = new ScrollPane(consoleText, scrollStyle);
        consoleScroll.setName("outputScroll");
        consoleScroll.setScrollingDisabled(true, false);
        consoleScroll.setFadeScrollBars(false);
        consoleScroll.setOverscroll(false, false);
        consoleBox.add(consoleScroll).grow().minWidth(0).minHeight(0f).row();

        successSummaryRow = new Table();
        successSummaryLabel = wrapLabel("2 tanaman dipanen!", termEmeraldStyle);
        retryButton = new TextButton("Coba lagi", softBtnStyle);
        retryButton.setName("retryPuzzle");
        retryButton.addListener(onAction(SoundBank.Sfx.STOP, this::resetAttempt));
        returnHabitatButton = new TextButton("Kembali", primaryCyanStyle);
        returnHabitatButton.setName("returnHabitatPuzzle");
        returnHabitatButton.addListener(onAction(null, world::closePanel));
        successSummaryRow.add(successSummaryLabel).growX().minWidth(0).left();
        successSummaryRow.add(retryButton).height(28f).padRight(6f);
        successSummaryRow.add(returnHabitatButton).height(28f);
        successSummaryRowCell = consoleBox.add(successSummaryRow).growX().minWidth(0);
        outputWindow.body().add(consoleBox).grow().minSize(0f);
        termLabels.addAll(List.of(missionTitleLabel, goalStatusLabel, goalSummaryLabel, puzzleHintLabel, missionLimitsLabel,
            functionsHeader, missionApiLabel, consoleTitleLabel, consoleDetailLabel, successSummaryLabel));

        // The wheel scrolls whatever is under the pointer; the map handles it everywhere else.
        stage.addCaptureListener(new InputListener() {
            @Override
            public boolean mouseMoved(InputEvent event, float x, float y) {
                Actor target = event.getTarget();
                while (target != null && target != editor && !(target instanceof ScrollPane)) target = target.getParent();
                stage.setScrollFocus(target);
                return false;
            }

            /** Ctrl + wheel over the Code, Mission or Output window changes the terminal font size. */
            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                if (!com.badlogic.gdx.scenes.scene2d.utils.UIUtils.ctrl() || com.badlogic.gdx.scenes.scene2d.utils.UIUtils.alt()) return false;
                if (!pointerOverTerminalWindow()) return false;
                long now = System.nanoTime();
                if (now - lastFontWheelNanos >= CodeFontSize.WHEEL_INTERVAL_NANOS) {
                    lastFontWheelNanos = now;
                    changeTerminalFont(CodeFontSize.wheelDirection(amountY));
                }
                event.stop(); // neither the map zoom nor the editor's own scrolling gets this wheel turn
                return true;
            }
        });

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
        Table missionMapBody = new Table();
        missionMapBody.top().left().padRight(8f);
        p1MissionCard = new Table();
        p1MissionCard.setBackground(cardCyanBg);
        p1MissionCard.pad(10f, 12f, 10f, 12f);
        p1MissionStatusLabel = new Label("P1 • TERSEDIA", cyanStyle);
        p1MissionDetailLabel = wrapLabel("Panen dua tanaman matang Bio-Dome (0,0) & (1,0).", mutedStyle);
        p1MissionCard.add(p1MissionStatusLabel).growX().minWidth(0).left().row();
        p1MissionCard.add(p1MissionDetailLabel).growX().minWidth(0).left().padTop(4f);
        missionMapBody.add(p1MissionCard).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();

        p2MissionStatusLabel = wrapLabel("P2 Loop: selesaikan P1 untuk membuka.", mutedStyle);
        missionMapBody.add(p2MissionStatusLabel).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();
        p3MissionStatusLabel = wrapLabel("P3 Sensor: selesaikan P2 untuk membuka.", mutedStyle);
        missionMapBody.add(p3MissionStatusLabel).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();
        p4MissionStatusLabel = wrapLabel("P4 Irigasi: selesaikan P3 untuk membuka.", mutedStyle);
        missionMapBody.add(p4MissionStatusLabel).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();
        p5MissionStatusLabel = wrapLabel("P5 Kebun Berubah: selesaikan P4 untuk membuka.", mutedStyle);
        missionMapBody.add(p5MissionStatusLabel).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();
        for (PuzzleDefinition puzzle : PuzzleDefinition.values()) {
            if (!puzzle.isBonus() && puzzle.number() <= 5) continue; // P1-P5 have their own cards above
            Label label = wrapLabel(puzzle.code() + " " + puzzle.title() + ": selesaikan " + puzzle.prerequisite().code() + " untuk membuka.", mutedStyle);
            bonusMissionLabels.put(puzzle, label);
            missionMapBody.add(label).growX().minWidth(0).pad(4f, 4f, 8f, 4f).row();
        }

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
            TextButton tab = new TextButton(puzzle.code(), hudPillBtnStyle);
            tab.addListener(onAction(() -> selectScorePuzzle(puzzle)));
            scorePuzzleTabs.add(tab).height(24f).growX().padRight(4f);
        }
        accountCard.add(scorePuzzleTabs).growX().minWidth(0).colspan(3).padTop(6f).row();

        backendBestScoreLabel = new Label("Rekor P1: masuk untuk melihat", mutedStyle);
        accountCard.add(backendBestScoreLabel).growX().minWidth(0).left().colspan(3).padTop(4f).row();

        Table leaderboardRow = new Table();
        backendLeaderboardLabel = wrapLabel("Papan skor P1: tekan Muat skor", mutedStyle);
        leaderboardRow.add(backendLeaderboardLabel).growX().minWidth(0).left().padRight(8f);
        refreshLeaderboardButton = new TextButton("Muat skor", softBtnStyle);
        refreshLeaderboardButton.addListener(onAction(this::refreshBackendLeaderboard));
        leaderboardRow.add(refreshLeaderboardButton).height(30f).right();
        accountCard.add(leaderboardRow).growX().minWidth(0).colspan(3).padTop(6f).row();

        saveScoreButton = new TextButton("Coba simpan skor P1 lagi", softBtnStyle);
        saveScoreButton.addListener(onAction(() -> saveCurrentScore(coordinator.view())));
        saveScoreButtonCell = accountCard.add(saveScoreButton).height(0f).growX().colspan(3).padTop(0f);
        accountCard.row();

        backendStatusLabel = wrapLabel("Masuk agar rekor tersimpan di backend lokal.", mutedStyle);
        accountCard.add(backendStatusLabel).growX().minWidth(0).left().colspan(3).padTop(4f);
        missionMapBody.add(accountCard).growX().minWidth(0).pad(0f, 4f, 8f, 4f).row();

        Table pGrid = new Table();
        pGrid.defaults().pad(4f).growX().minWidth(0);
        for (int p = 6; p <= 9; p++) {
            Table c = new Table();
            c.setBackground(cardNeutralBg);
            c.pad(7f, 10f, 7f, 10f);
            c.add(new Label("P" + p + " • BELUM TERSEDIA", hudMutedStyle)).left().growX().minWidth(0);
            pGrid.add(c);
            if ((p - 1) % 2 == 0) pGrid.row();
        }
        missionMapBody.add(pGrid).growX().minWidth(0).pad(0f, 0f, 8f, 0f).row();

        ScrollPane missionMapScroll = new ScrollPane(missionMapBody, scrollStyle);
        missionMapScroll.setName("missionMapScroll");
        missionMapScroll.setScrollingDisabled(true, false);
        missionMapScroll.setFadeScrollBars(false);
        missionMapScroll.setOverscroll(false, false);
        missionMapWindow.add(missionMapScroll).grow().minSize(0f).pad(4f, 6f, 8f, 6f).row();

        TextButton closeMissionBtn = new TextButton("Tutup [Esc]", primaryCyanStyle);
        closeMissionBtn.setName("closeMissionMap");
        closeMissionBtn.addListener(onAction(null, () -> closeAuxOverlays()));
        missionMapWindow.add(closeMissionBtn).height(32f).right().pad(0f, 10f, 8f, 10f);

        // --- 6. Settings [O] ---
        settingsWindow = createBaseWindow(" SETELAN & AKSESIBILITAS", glassWindowStyle, 480f, 386f);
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

        codeFontLabel = new Label("", hudBoldStyle);
        fontSmallerBtn = new TextButton("A-", softBtnStyle);
        fontSmallerBtn.setName("fontSmaller");
        fontSmallerBtn.addListener(onAction(() -> changeTerminalFont(-1)));
        fontSmallerBtn.addListener(new TextTooltip("Perkecil font terminal (Ctrl+-)", tooltipStyle));
        fontLargerBtn = new TextButton("A+", softBtnStyle);
        fontLargerBtn.setName("fontLarger");
        fontLargerBtn.addListener(onAction(() -> changeTerminalFont(1)));
        fontLargerBtn.addListener(new TextTooltip("Perbesar font terminal (Ctrl++)", tooltipStyle));
        fontResetBtn = new TextButton("Reset", softBtnStyle);
        fontResetBtn.setName("fontReset");
        fontResetBtn.addListener(onAction(() -> changeTerminalFont(0)));
        fontResetBtn.addListener(new TextTooltip("Kembalikan ke 100% (Ctrl+0)", tooltipStyle));
        Table fontRow = new Table();
        fontRow.add(codeFontLabel).growX().minWidth(0);
        fontRow.add(fontSmallerBtn).width(44f).height(30f).padLeft(6f);
        fontRow.add(fontLargerBtn).width(44f).height(30f).padLeft(6f);
        fontRow.add(fontResetBtn).width(62f).height(30f).padLeft(6f);
        Label fontHint = new Label("Ctrl+roda mouse di jendela Kode, Misi, atau Output juga mengubah ukuran font.", hudMutedStyle);
        fontHint.setWrap(true);
        optCard.add(fontRow).growX().minWidth(0).padBottom(2f).row();
        optCard.add(fontHint).growX().minWidth(0).height(Math.max(18f, 30f)).row();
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

        // Solid frame and a dimmed screen behind it, so the HUD never reads through the dialog.
        WindowStyle dialogWindowStyle = new WindowStyle(
            uiBoldFont, COL_TEXT_PRIMARY,
            makePixelWindow(Color.valueOf("101A2BFF"), COL_RUST, true)
        );
        dialogWindowStyle.stageBackground = makeSolidColor(Color.valueOf("02040AB8"), 2, 2);
        exitDialog = new ExitConfirmationDialog(
            dialogWindowStyle,
            new LabelStyle(uiFont, COL_TEXT_SECONDARY),
            primaryCyanStyle,
            exitButtonStyle
        );
        titleDialog = ExitConfirmationDialog.returnToTitle(
            () -> { if (returnToTitleAction != null) returnToTitleAction.run(); },
            dialogWindowStyle,
            new LabelStyle(uiFont, COL_TEXT_SECONDARY),
            primaryCyanStyle,
            exitButtonStyle
        );

        stage.addActor(emoteMenu);
        stage.addActor(inspection);
        stage.addActor(outputWindow);
        stage.addActor(missionWindow);
        stage.addActor(terminal);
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
        loadSavedProgress();
        syncPuzzle();
        if (scoreBackend.isLoggedIn()) {
            backendStatusLabel.setText("Login sebagai " + scoreBackend.getUsername() + ".");
            refreshBackendBestScore();
            syncOnlineProgress();
        }
    }

    public Stage stage() { return stage; }

    /** Adds the story button to the dock; it runs {@code replay}. */
    public void enableStory(Runnable replay) {
        storyReplay = replay;
        if (!storyBtn.hasParent()) dock.add(storyBtn);
    }

    /** Closes floating panels and releases the editor while dialogue is open. */
    public void beginDialogue() {
        closeAuxOverlays();
        closeEmoteMenu();
        focusBeforeDialogue = stage.getKeyboardFocus();
        stage.cancelTouchFocus();
        stage.unfocusAll();
    }

    /** Returns the keyboard to where it was, if that control is still on screen. */
    public void endDialogue() {
        if (focusBeforeDialogue != null && focusBeforeDialogue.ascendantsVisible()) {
            stage.setKeyboardFocus(focusBeforeDialogue);
        }
        focusBeforeDialogue = null;
    }
    public boolean hasOpenOverlay() { return activeOverlay != AuxOverlay.NONE || isExitConfirmationOpen(); }
    public boolean isExitConfirmationOpen() { return exitDialog.hasParent() || titleDialog.hasParent(); }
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

    /** Window X / Alt+F4: confirm, then close the game. */
    public void showExitConfirmation() {
        closeEmoteMenu();
        titleDialog.hide(null);
        exitDialog.open(stage);
    }

    /** HUD Keluar button: back to the title screen when the game allows it, otherwise close the game. */
    public void showLeaveConfirmation() {
        if (returnToTitleAction == null) {
            showExitConfirmation();
            return;
        }
        closeEmoteMenu();
        if (exitDialog.hasParent()) return;
        titleDialog.open(stage);
    }

    public void setReturnToTitleAction(Runnable action) { returnToTitleAction = action; }

    public void setResetViewAction(Runnable action) { resetViewAction = action; }

    // Accessors let listeners created inside the constructor reach fields assigned later.
    private MarsWindow terminal() { return terminal; }
    private MarsWindow missionWindow() { return missionWindow; }
    private MarsWindow outputWindow() { return outputWindow; }

    private void runCode() {
        runSource = editor.getText();
        saveCurrentDraft();
        outputPending = true;
        coordinator.run(runSource);
        focusEditor();
    }

    private void resetAttempt() {
        coordinator.reset();
        focusEditor();
    }

    private void focusEditor() {
        if (!terminal.isMinimized()) stage.setKeyboardFocus(editor);
    }

    private void showCodeWindow() {
        terminal.setMinimized(false);
        terminal.toFront();
        stage.setKeyboardFocus(editor);
    }

    /** Dock button: reopen or restore the window, or close it when it is already showing. */
    private void toggleWorkspaceWindow(MarsWindow window) {
        boolean show = !window.isOpen() || window.isMinimized();
        window.setOpen(show);
        if (show) {
            window.setMinimized(false);
            window.toFront();
        }
        updateWorkspaceVisibility();
    }

    private void updateWorkspaceVisibility() {
        boolean coding = world.mode() == HabitatWorld.Mode.TERMINAL;
        terminal.setVisible(coding);
        missionWindow.setVisible(coding && missionWindow.isOpen());
        outputWindow.setVisible(coding && outputWindow.isOpen());
    }

    /** First layout only: code and output on the left, mission on the right, Bio-Dome visible between them. */
    private void placeWorkspace() {
        if (workspacePlaced) return;
        workspacePlaced = true;
        float sw = stage.getViewport().getWorldWidth();
        float top = stage.getViewport().getWorldHeight() - HUD_SPACE;
        terminal.setSize(372f, 250f);
        terminal.setPosition(WINDOW_MARGIN, top - 250f);
        outputWindow.setSize(372f, 228f);
        outputWindow.setPosition(WINDOW_MARGIN, top - 250f - 8f - 228f);
        missionWindow.setSize(300f, 420f);
        missionWindow.setPosition(sw - WINDOW_MARGIN - 300f, top - 420f);
    }

    private void addWindowControls(MarsWindow window, String name, Button.ButtonStyle iconStyle,
                                   TextTooltip.TextTooltipStyle tooltipStyle) {
        window.setTitleControls(new Actor[0], new Actor[]{
            iconButton("minimize" + name, ICON_MINIMIZE, COL_TEXT_PRIMARY, "Kecilkan / buka", iconStyle, tooltipStyle,
                SoundBank.Sfx.CLICK, () -> window.setMinimized(!window.isMinimized())),
            iconButton("close" + name, ICON_CLOSE, COL_CORAL, "Tutup (buka lagi dari bawah)", iconStyle, tooltipStyle,
                SoundBank.Sfx.PANEL_CLOSE, () -> {
                    window.setOpen(false);
                    updateWorkspaceVisibility();
                })
        });
    }

    private TextButton puzzleTab(PuzzleDefinition puzzle, TextButtonStyle style, Table tabs) {
        TextButton tab = new TextButton(puzzle.code(), style);
        tab.setName("selectPuzzle" + (puzzle.isBonus() ? puzzle.code() : puzzle.number()));
        tab.pad(0f, 2f, 0f, 2f);
        tab.addListener(onAction(() -> changePuzzle(puzzle)));
        tabs.add(tab);
        return tab;
    }

    private void syncPuzzleTab(TextButton tab, PuzzleDefinition puzzle, RunCoordinator.View view, boolean unlocked) {
        tab.setDisabled(!view.canRun() || !unlocked);
        tab.setText(puzzle.code() + (unlocked ? "" : "x"));
        tab.getLabel().setColor(view.puzzle() == puzzle ? COL_AMBER : Color.WHITE);
        tab.getColor().a = unlocked ? 1f : 0.5f;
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
            backendBestScoreLabel.setText("Rekor " + puzzle.code() + ": masuk untuk melihat");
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
        drainUiUpdates();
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
            stage.setScrollFocus(null);
            if (mode == HabitatWorld.Mode.TERMINAL) placeWorkspace();
            updateWorkspaceVisibility();
            updateAuxOverlayVisibility();
            if (mode == HabitatWorld.Mode.TERMINAL) {
                showCodeWindow();
            } else if (mode == HabitatWorld.Mode.INSPECTION) {
                centerWindow(inspection);
                inspection.toFront();
                stage.setKeyboardFocus(inspection);
            }
            shown = mode;
        }

        editorPanel.setBackground(stage.getKeyboardFocus() == editor
            ? (highContrastFocus ? editorFocusHighBg : editorFocusStdBg)
            : editorNormalBg);
        updateVisibleEditorGutter();

        HabitatWorld.Facility nearby = world.nearbyFacility();
        boolean exploring = mode == HabitatWorld.Mode.EXPLORING && activeOverlay == AuxOverlay.NONE;
        dock.setVisible(mode == HabitatWorld.Mode.TERMINAL);
        bottomPromptBox.setVisible(exploring && (nearby != null || exploreHintTime > 0f));
        if (nearby == HabitatWorld.Facility.ROVER) {
            bottomPromptBox.setBackground(promptNearBg);
            prompt.setText("Klik Rover atau tekan [E] untuk edit kode Python");
        } else if (nearby == HabitatWorld.Facility.PANEL) {
            bottomPromptBox.setBackground(promptNearBg);
            prompt.setText("[E] atau klik Panel Telemetri untuk melihat briefing " + coordinator.view().puzzle().code());
        } else {
            bottomPromptBox.setBackground(promptIdleBg);
            prompt.setText("[WASD] Jalan • [Spasi] Lompat • Scroll: zoom • Klik kanan: geser peta");
        }
    }

    private void changePuzzle(PuzzleDefinition selected) {
        PuzzleDefinition previous = coordinator.view().puzzle();
        if (previous == selected) return;
        String draft = editor.getText();
        if (!coordinator.selectPuzzle(selected)) return;
        drafts.put(previous, draft);
        progressStore.saveDraft(progressUser(), previous, draft);
        editor.setText(drafts.getOrDefault(selected, selected.starter()));
        editor.setCursorPosition(editor.getText().length());
        stage.setKeyboardFocus(editor);
    }

    private void postUi(Runnable action) {
        if (!disposed) {
            pendingUiUpdates.add(action);
        }
    }

    private void drainUiUpdates() {
        while (!disposed) {
            Runnable task = pendingUiUpdates.poll();
            if (task == null) break;
            task.run();
        }
    }

    private void registerBackendAccount() {
        if (backendAccountBusy || disposed) return;
        String username = backendUsernameField.getText().trim();
        String password = backendPasswordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            backendStatusLabel.setText("Isi nama akun dan kata sandi dulu.");
            return;
        }

        backendAccountBusy = true;
        backendStatusLabel.setText("Mendaftarkan akun...");
        backendWorker.execute(() -> {
            try {
                scoreBackend.register(username, password);
                postUi(() -> {
                    backendAccountBusy = false;
                    backendStatusLabel.setText("Akun dibuat. Tekan Masuk dengan kata sandi yang sama.");
                });
            } catch (Exception error) {
                postUi(() -> {
                    backendAccountBusy = false;
                    backendStatusLabel.setText("Daftar gagal: " + ScoreBackendClient.errorMessage(error));
                });
            }
        });
    }

    private void loginBackendAccount() {
        if (backendAccountBusy || disposed) return;
        String username = backendUsernameField.getText().trim();
        String password = backendPasswordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            backendStatusLabel.setText("Isi nama akun dan kata sandi dulu.");
            return;
        }

        backendAccountBusy = true;
        backendStatusLabel.setText("Menghubungi server untuk masuk...");
        backendWorker.execute(() -> {
            try {
                scoreBackend.login(username, password);
                String signedIn = scoreBackend.getUsername();
                postUi(() -> {
                    backendAccountBusy = false;
                    backendPasswordField.setText("");
                    backendStatusLabel.setText("Login sebagai " + signedIn + ".");
                    loadSavedProgress();
                    refreshBackendBestScore();
                    syncOnlineProgress();
                });
            } catch (Exception error) {
                postUi(() -> {
                    backendAccountBusy = false;
                    backendStatusLabel.setText("Login gagal: " + ScoreBackendClient.errorMessage(error));
                });
            }
        });
    }

    private void logoutBackendAccount() {
        if (backendAccountBusy || disposed) return;
        backendAccountBusy = true;
        backendStatusLabel.setText("Keluar dari akun...");
        backendWorker.execute(() -> {
            try {
                scoreBackend.logout();
                postUi(() -> {
                    backendAccountBusy = false;
                    bestScoreRequestSeq++;
                    backendStatusLabel.setText("Kamu sudah keluar dari akun.");
                    backendBestScoreLabel.setText("Rekor " + ScoreBackendClient.puzzleId(selectedScorePuzzle) + ": masuk untuk melihat");
                });
            } catch (Exception error) {
                postUi(() -> {
                    backendAccountBusy = false;
                    backendStatusLabel.setText("Gagal keluar: " + ScoreBackendClient.errorMessage(error));
                });
            }
        });
    }

    private void refreshBackendBestScore() {
        if (disposed) return;
        PuzzleDefinition requestedPuzzle = selectedScorePuzzle;
        String tag = ScoreBackendClient.puzzleId(requestedPuzzle);
        long requestSeq = ++bestScoreRequestSeq;
        backendBestScoreLabel.setText("Rekor " + tag + ": memuat...");
        backendWorker.execute(() -> {
            try {
                Integer bestScore = scoreBackend.getBestScore(requestedPuzzle);
                postUi(() -> {
                    if (requestSeq != bestScoreRequestSeq || selectedScorePuzzle != requestedPuzzle) return;
                    if (bestScore == null) {
                        backendBestScoreLabel.setText("Rekor " + tag + ": belum ada skor");
                    } else {
                        backendBestScoreLabel.setText("Rekor terbaik " + tag + ": " + bestScore + " aksi");
                    }
                });
            } catch (Exception error) {
                postUi(() -> {
                    if (requestSeq != bestScoreRequestSeq || selectedScorePuzzle != requestedPuzzle) return;
                    backendBestScoreLabel.setText("Rekor " + tag + " belum bisa dimuat.");
                });
            }
        });
    }

    private void refreshBackendLeaderboard() {
        if (disposed) return;
        PuzzleDefinition requestedPuzzle = selectedScorePuzzle;
        String tag = ScoreBackendClient.puzzleId(requestedPuzzle);
        long requestSeq = ++scoreBoardRequestSeq;
        refreshLeaderboardButton.setDisabled(true);
        backendLeaderboardLabel.setText("Papan skor " + tag + ": memuat...");
        backendWorker.execute(() -> {
            try {
                List<String> rows = scoreBackend.getLeaderboard(requestedPuzzle);
                postUi(() -> {
                    if (requestSeq != scoreBoardRequestSeq || selectedScorePuzzle != requestedPuzzle) return;
                    refreshLeaderboardButton.setDisabled(false);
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
                });
            } catch (Exception error) {
                postUi(() -> {
                    if (requestSeq != scoreBoardRequestSeq || selectedScorePuzzle != requestedPuzzle) return;
                    refreshLeaderboardButton.setDisabled(false);
                    backendLeaderboardLabel.setText("Papan skor " + tag + " belum bisa dimuat. Cek koneksi lalu coba lagi.");
                });
            }
        });
    }

    private void saveCurrentScore(RunCoordinator.View view) {
        if (disposed) return;
        if (view.status() != Status.SUCCESS) {
            backendStatusLabel.setText("Selesaikan puzzle dulu sebelum menyimpan skor.");
            return;
        }

        if (!scoreBackend.isLoggedIn()) {
            backendStatusLabel.setText("Masuk dulu agar skor bisa disimpan ke akunmu.");
            return;
        }

        if (scoreSavingGeneration == view.generation()) {
            return;
        }

        if (scoreSubmissionGeneration != view.generation()) {
            scoreSubmissionGeneration = view.generation();
            scoreSubmissionId = UUID.randomUUID().toString();
        }

        scoreAttemptedGeneration = view.generation();
        scoreSavingGeneration = view.generation();

        final PuzzleDefinition puzzle = view.puzzle();
        final long generation = view.generation();
        final String submissionId = scoreSubmissionId;
        final int actionCount = puzzle.scenarioCount() > 1 ? view.totalActions() : view.snapshot().actionCount();
        final int waterUsed = puzzle.scenarioCount() > 1 ? view.totalWaterUsed() : view.snapshot().waterUsed();
        final String tag = ScoreBackendClient.puzzleId(puzzle);

        backendStatusLabel.setText("Menyimpan skor " + tag + "...");
        backendWorker.execute(() -> {
            try {
                scoreBackend.submitScore(submissionId, puzzle, actionCount, waterUsed);
                postUi(() -> {
                    if (scoreSavingGeneration == generation) scoreSavingGeneration = -1;
                    scoreSavedGeneration = generation;
                    backendStatusLabel.setText("Skor " + tag + " berhasil disimpan.");
                    if (activeOverlay == AuxOverlay.MISSION_MAP && selectedScorePuzzle == puzzle) {
                        refreshBackendBestScore();
                        refreshBackendLeaderboard();
                    }
                });
            } catch (Exception error) {
                postUi(() -> {
                    if (scoreSavingGeneration == generation) scoreSavingGeneration = -1;
                    backendStatusLabel.setText("Skor " + tag + " belum tersimpan: " + ScoreBackendClient.errorMessage(error));
                });
            }
        });
    }

    /** Rescue bar: slides up by one step per newly finished puzzle; restored progress jumps. */
    private void syncRescue(boolean justSolved) {
        RescueProgress rescue = RescueProgress.of(coordinator.completedPuzzles());
        if (rescue.done() != rescueDone) {
            // Only a puzzle solved right now animates; progress restored from the save or server just appears.
            boolean step = justSolved && rescueDone >= 0 && rescue.done() == rescueDone + 1;
            rescueDone = rescue.done();
            rescueBar.setProgress(rescue.fraction(), step && !reducedMotion);
            rescueFlash = step && !rescue.isComplete() ? RESCUE_FLASH_SECONDS : 0f;
        }
        if (rescueFlash > 0f) rescueFlash = Math.max(0f, rescueFlash - Math.min(Gdx.graphics.getDeltaTime(), 0.1f));
        rescueLabel.setText(rescueFlash > 0f ? "+1  SINYAL KAPAL MENGUAT • " + rescue.done() + "/" + rescue.total() : rescue.label());
        rescueLabel.setColor(rescueFlash > 0f || rescue.isComplete() ? COL_EMERALD : COL_CYAN);
    }

    /** The rescue bar's text, for checks. */
    String rescueText() {
        return rescueLabel.getText().toString();
    }

    private void syncPuzzle() {
        RunCoordinator.View view = coordinator.view();
        shownPuzzle = view;
        var snap = view.snapshot();

        boolean watering = view.puzzle().watering();
        // Several scenarios: results add up over all of them (P4-P9, bonus puzzles).
        boolean multi = view.puzzle().scenarioCount() > 1;
        int harvests = view.puzzle().harvesting() ? snap.harvestCount() : view.puzzle().targetCount() - snap.remainingTargets().size();
        String goalVerb = goalVerb(view.puzzle());
        int actions = snap.actionCount();
        int maxActions = view.puzzle().actionLimit();
        int targets = view.puzzle().targetCount();
        terminal.getTitleLabel().setText(view.puzzle().fileName());
        puzzleTabs.forEach((puzzle, tab) -> syncPuzzleTab(tab, puzzle, view, coordinator.isUnlocked(puzzle)));
        p2MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.TWO) ? "P2 LOOP • SELESAI (SESI)" : coordinator.isUnlocked(PuzzleDefinition.TWO) ? "P2 LOOP • TERSEDIA — pilih P2 di jendela Misi Rover." : "P2 LOOP • TERKUNCI — selesaikan P1.");
        p3MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.THREE) ? "P3 SENSOR • SELESAI (SESI)" : coordinator.isUnlocked(PuzzleDefinition.THREE) ? "P3 SENSOR • TERSEDIA — pilih P3 di jendela Misi Rover." : "P3 SENSOR • TERKUNCI — selesaikan P2.");
        p4MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.FOUR) ? "P4 IRIGASI • SELESAI (2 SKENARIO)" : coordinator.isUnlocked(PuzzleDefinition.FOUR) ? "P4 IRIGASI • TERSEDIA — kode sama, dua skenario." : "P4 IRIGASI • TERKUNCI — selesaikan P3.");
        p5MissionStatusLabel.setText(coordinator.isCompleted(PuzzleDefinition.FIVE) ? "P5 KEBUN BERUBAH • SELESAI (3 SKENARIO)" : coordinator.isUnlocked(PuzzleDefinition.FIVE) ? "P5 KEBUN BERUBAH • TERSEDIA — kode sama, 3 skenario." : "P5 KEBUN BERUBAH • TERKUNCI — selesaikan P4.");
        bonusMissionLabels.forEach((puzzle, label) -> {
            String name = puzzle.code() + " " + puzzle.title().toUpperCase(java.util.Locale.ROOT);
            label.setText(coordinator.isCompleted(puzzle) ? name + " • SELESAI (" + puzzle.scenarioCount() + " SKENARIO)"
                : coordinator.isUnlocked(puzzle) ? name + " • TERSEDIA — peta " + puzzle.columns() + "x" + puzzle.rows() + ", " + puzzle.scenarioCount() + " skenario."
                : name + " • TERKUNCI — selesaikan " + puzzle.prerequisite().code() + ".");
        });
        if (helpPuzzle != view.puzzle()) {
            helpPuzzle = view.puzzle();
            helpTier = 0;
            String heading = helpPuzzle.code() + " - " + helpPuzzle.title();
            missionTitleLabel.setText(heading);
            missionLimitsLabel.setText("Batas: " + helpPuzzle.limits());
            missionApiLabel.setText(String.join("\n", helpPuzzle.apiReference()));
            inspection.getTitleLabel().setText(" PANEL TELEMETRI BIO-DOME | " + helpPuzzle.code());
            inspectIntroLabel.setText(heading + ": " + helpPuzzle.instruction());
            inspectLimitsLabel.setText("• Batas: " + helpPuzzle.limits() + ".");
            logHeaderLabel.setText(helpPuzzle.isBonus()
                ? "PUZZLE TAMBAHAN " + helpPuzzle.code() + " - " + helpPuzzle.title().toUpperCase(java.util.Locale.ROOT)
                : "PUZZLE " + helpPuzzle.number() + " / 9");
            var notes = helpPuzzle.logNotes();
            for (int i = 0; i < logNoteLabels.length; i++) logNoteLabels[i].setText("• " + notes.get(i));
        }
        StringBuilder help = new StringBuilder(view.puzzle().instruction());
        for (int t = 1; t <= helpTier; t++) help.append("\n\nPetunjuk ").append(t).append(": ").append(view.puzzle().hint(t));
        puzzleHintLabel.setText(help.toString());
        boolean moreHints = helpTier < PuzzleDefinition.HINT_TIERS;
        nextHintBtn.setDisabled(!moreHints);
        nextHintBtn.setText(moreHints ? "Petunjuk (" + (helpTier + 1) + "/" + PuzzleDefinition.HINT_TIERS + ")" : "Semua petunjuk dibuka");
        puzzleStats.setText(view.puzzle().code() + " | Panen " + harvests + "/" + targets + " | Aksi " + actions + "/" + maxActions);
        goalSummaryLabel.setText("Panen " + harvests + "/" + targets + " • Aksi " + actions + "/" + maxActions);

        if (!watering && !view.puzzle().harvesting()) {
            String label = view.puzzle().planting() ? "Tanam" : "Aktif";
            puzzleStats.setText(view.puzzle().code() + " | " + label + " " + harvests + "/" + targets + " | Skenario " + view.scenarioNumber() + "/" + view.scenarioCount() + " | Aksi " + actions + "/" + maxActions);
            goalSummaryLabel.setText(label + " " + harvests + "/" + targets + " • Aksi " + actions + "/" + maxActions);
        }
        if (watering) {
            puzzleStats.setText(view.puzzle().code() + " | Air " + snap.waterRemaining() + "/" + targets + " | Skenario " + view.scenarioNumber() + "/" + view.scenarioCount() + " | Aksi " + actions + "/" + maxActions);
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
        syncRescue(st == Status.SUCCESS);

        String currentPuzzleTag = view.puzzle().code();
        if (st == Status.SUCCESS) {
            if (progressSavedGeneration != view.generation()) {
                progressSavedGeneration = view.generation();
                saveCurrentDraft();
                progressStore.saveCompleted(progressUser(), coordinator.completedPuzzles());
            }
            if (!scoreBackend.isLoggedIn()) {
                backendStatusLabel.setText("Puzzle " + currentPuzzleTag + " sukses. Masuk untuk menyimpan skornya.");
            } else if (scoreAttemptedGeneration != view.generation()) {
                saveCurrentScore(view);
            }
        }

        boolean loggedIn = scoreBackend.isLoggedIn();
        backendLoginButton.setDisabled(loggedIn || backendAccountBusy);
        backendRegisterButton.setDisabled(loggedIn || backendAccountBusy);
        backendLogoutButton.setDisabled(!loggedIn || backendAccountBusy);
        backendUsernameField.setDisabled(loggedIn || backendAccountBusy);
        backendPasswordField.setDisabled(loggedIn || backendAccountBusy);

        boolean scoreCanBeSaved = st == Status.SUCCESS && loggedIn;
        boolean scoreSaving = scoreSavingGeneration == view.generation();
        saveScoreButton.setVisible(scoreCanBeSaved);
        saveScoreButtonCell.height(scoreCanBeSaved ? 30f : 0f).padTop(scoreCanBeSaved ? 4f : 0f);
        saveScoreButton.setDisabled(!scoreCanBeSaved || scoreSavedGeneration == view.generation() || scoreSaving);
        saveScoreButton.setText(scoreSavedGeneration == view.generation()
                ? "Skor " + currentPuzzleTag + " tersimpan"
                : scoreSaving ? "Menyimpan skor " + currentPuzzleTag + "..."
                : "Coba simpan skor " + currentPuzzleTag + " lagi");

        runButton.setDisabled(!view.canRun());
        stopButton.setDisabled(!view.canStop());
        runButton.getColor().a = view.canRun() ? 1f : 0.45f;
        stopButton.getColor().a = view.canStop() ? 1f : 0.45f;

        boolean hasOutput = view.output() != null && !view.output().isBlank();
        boolean hasResult = st != Status.READY && st != Status.PREPARING && st != Status.RUNNING;
        if (outputPending && hasResult) {
            // Once per Run: a window the player closes stays closed until the next Run.
            outputPending = false;
            outputWindow.setOpen(true);
            outputWindow.setMinimized(false);
            updateWorkspaceVisibility();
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
                hint = multi && !watering ? "Skenario " + view.scenarioNumber() + "/" + view.scenarioCount() + ": amati rover bekerja. Lulus " + view.scenariosPassed() + "/" + view.scenarioCount() + "."
                    : watering ? "Skenario " + view.scenarioNumber() + "/" + view.scenarioCount() + ": amati petak kering menjadi lembap. Lulus " + view.scenariosPassed() + "/" + view.scenarioCount() + "." : "Amati rover bergerak dan memanen di Bio-Dome kanan.";
            }
            case SUCCESS -> {
                consoleBox.setBackground(consoleSuccessBg);
                consoleTitleLabel.setColor(COL_EMERALD);
                title = "Sukses! " + harvests + "/" + targets + " tanaman dipanen (" + actions + "/" + maxActions + " aksi).";
                int totalActs = multi ? view.totalActions() : actions;
                int stars = view.puzzle().efficiencyStars(totalActs);
                String rating = "Efisiensi " + stars + "/3" + (stars == 3 ? " (optimal)"
                    : ", optimal " + view.puzzle().referenceActions() + " aksi");
                hint = "Pencapaian sesi tercatat. " + rating + ". Skor " + currentPuzzleTag + " dikirim otomatis jika kamu sudah login.";
                if (multi) {
                    title = "Sukses! " + view.scenariosPassed() + "/" + view.scenarioCount() + " skenario lulus.";
                    hint = "Total " + view.totalActions() + " aksi" + (watering ? " dan " + view.totalWaterUsed() + " air" : "") + ". " + rating
                        + ". Skor " + currentPuzzleTag + " dikirim otomatis jika kamu sudah login.";
                }
            }
            case INCOMPLETE -> {
                consoleBox.setBackground(consoleWarnBg);
                consoleTitleLabel.setColor(COL_AMBER);
                title = view.puzzle().rejectsYoungHarvest() && snap.invalidHarvestCount() > 0
                    ? "Tidak lulus: mencoba panen tanaman muda." : "Target belum selesai (" + harvests + "/" + targets + " dipanen).";
                if (watering) title = "Belum lulus: " + view.scenarioId() + " (" + harvests + "/" + targets + " petak disiram).";
                else if (multi) title = "Belum lulus: " + view.scenarioId() + " (" + harvests + "/" + targets + " " + goalVerb + ").";
                hint = watering ? view.message() + " Gunakan needs_water() agar air tidak terbuang pada petak lembap."
                    : multi ? view.message() + " Buka jendela Misi untuk petunjuk bertahap." : view.puzzle() == PuzzleDefinition.THREE ? view.message() + " " + view.puzzle().instruction() : "Panen setiap tanaman dari x=0 sampai x=" + (targets - 1) + ". Buka jendela Misi untuk petunjuk bertahap.";
            }
            case LIMIT_EXCEEDED -> {
                consoleBox.setBackground(consoleWarnBg);
                consoleTitleLabel.setColor(COL_AMBER);
                boolean apiLimit = isApiCallLimitExceeded(view);
                if (apiLimit) {
                    title = "Batas panggilan API terlampaui (" + snap.apiCallCount() + ").";
                    hint = "Terlalu banyak panggilan sensor/API (misalnya loop tanpa berhenti). Periksa kondisi loop.";
                } else {
                    title = "Batas aksi terlampaui (" + actions + "/" + maxActions + ").";
                    hint = "Kurangi langkah gerak/aksi agar <= " + maxActions + " aksi per skenario.";
                }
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
        successSummaryRowCell.height(showSuccessActions ? 46f : 0f).padTop(showSuccessActions ? 4f : 0f);
        int summaryActs = multi ? view.totalActions() : actions;
        String starText = st == Status.SUCCESS ? "  [" + "*".repeat(view.puzzle().efficiencyStars(summaryActs))
            + "-".repeat(3 - view.puzzle().efficiencyStars(summaryActs)) + "]" : "";
        successSummaryLabel.setText((watering ? view.totalActions() + " aksi • " + view.totalWaterUsed() + " air"
            : multi ? view.totalActions() + " aksi • " + view.scenarioCount() + " skenario"
            : harvests + " dipanen • " + actions + " aksi") + starText);
    }

    /** Past participle of the puzzle goal, e.g. "3/4 ditanam". */
    private static String goalVerb(PuzzleDefinition puzzle) {
        if (puzzle.watering()) return "disiram";
        if (puzzle.planting()) return "ditanam";
        if (puzzle.activating()) return "diaktifkan";
        return "dipanen";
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
        StringBuilder sb = new StringBuilder();
        boolean markError = errorLine > 0 && errorSource != null && errorSource.equals(editor.getText());
        for (PythonCodeArea.Row row : editor.visibleRows()) {
            if (sb.length() > 0) sb.append('\n');
            if (row.first()) sb.append(markError && row.sourceLine() == errorLine ? "!" : "").append(row.sourceLine());
            else sb.append(' ');
        }
        lineNumbersLabel.setText(sb.toString());
    }

    /** Follows the replay, briefly keeps its last line, and hides it when the text no longer matches the Run. */
    private void syncReplayLine(float delta) {
        RunCoordinator.View view = coordinator.view();
        if (view.status() == Status.REPLAYING) lineHoldTime = LINE_HOLD_SECONDS;
        else lineHoldTime = Math.max(0f, lineHoldTime - Math.max(0f, delta));
        boolean show = lineHoldTime > 0f && editor.getText().equals(runSource);
        editor.setActiveLine(show ? view.activeLine() : 0);
    }

    /** One step larger (+1), smaller (-1), or back to 100% (0) for the editor and the Mission and Output windows. */
    void changeTerminalFont(int direction) {
        int next = CodeFontSize.step(codeFontPercent, direction);
        if (next == codeFontPercent) return;
        codeFontPercent = next;
        saveSettings();
        monoFont.getData().setScale(CodeFontSize.scale(next));
        termFont.getData().setScale(CodeFontSize.uiScale(next));
        termBoldFont.getData().setScale(CodeFontSize.uiScale(next));
        lineNumbersCell.width(CodeFontSize.gutterWidth(next));
        editor.fontChanged();
        for (Label label : termLabels) label.invalidateHierarchy();
        editorPanel.invalidateHierarchy();
        updateVisibleEditorGutter();
        refreshSettingsLabels();
    }

    /** Height of one code line, for checks. */
    float codeLineHeight() {
        return editor.getStyle().font.getLineHeight();
    }

    /** Whether the pointer is over the Code, Mission or Output window (not the map or the HUD). */
    private boolean pointerOverTerminalWindow() {
        Vector2 at = stage.screenToStageCoordinates(new Vector2(Gdx.input.getX(), Gdx.input.getY()));
        Actor hit = stage.hit(at.x, at.y, true);
        while (hit != null) {
            if (hit == terminal || hit == missionWindow || hit == outputWindow) return true;
            hit = hit.getParent();
        }
        return false;
    }

    /** A copy of a sans font that shares the original's texture, so it can have its own size. */
    private BitmapFont sharedTextureFont(String fntPath, BitmapFont like) {
        BitmapFont font = new BitmapFont(Gdx.files.internal(fntPath), like.getRegion(), false);
        font.setUseIntegerPositions(false);
        font.getData().setScale(CodeFontSize.uiScale(codeFontPercent));
        ownedFonts.add(font);
        return font;
    }

    private void refreshSettingsLabels() {
        reducedMotionBtn.setText("Kurangi Animasi Kamera & Partikel: " + (reducedMotion ? "AKTIF" : "MATI"));
        soundBtn.setText("Efek Suara: " + (SoundBank.isMuted() ? "MATI" : "AKTIF"));
        highContrastBtn.setText("Bingkai Fokus Kontras Tinggi: " + (highContrastFocus ? "AKTIF" : "STANDAR"));
        previewVisualBtn.setText("Preview Visual Outpost Pulih (Kosmetik): " + (outpostRestored ? "AKTIF" : "MATI"));
        codeFontLabel.setText("Ukuran font terminal: " + CodeFontSize.label(codeFontPercent));
        fontSmallerBtn.setDisabled(codeFontPercent <= CodeFontSize.MIN);
        fontLargerBtn.setDisabled(codeFontPercent >= CodeFontSize.MAX);
        fontResetBtn.setDisabled(codeFontPercent == CodeFontSize.DEFAULT);
    }

    public void resize(int width, int height) {
        float oldW = stage.getViewport().getWorldWidth(), oldH = stage.getViewport().getWorldHeight();
        stage.getViewport().update(width, height, true);
        if (workspacePlaced) {
            // Keep each window near the side it was on, so a larger screen frees the middle again.
            float dx = stage.getViewport().getWorldWidth() - oldW, dy = stage.getViewport().getWorldHeight() - oldH;
            for (MarsWindow window : List.of(terminal, missionWindow, outputWindow)) {
                boolean rightSide = window.getX() + window.getWidth() * 0.5f > oldW * 0.5f;
                window.moveBy(rightSide ? dx : 0f, dy);
            }
        }
        clampWorkspace();
        clampWindow(inspection);
        clampWindow(fieldLogWindow);
        clampWindow(missionMapWindow);
        clampWindow(settingsWindow);
    }

    public void draw(float delta) {
        stage.getViewport().apply();
        clampWorkspace();
        syncReplayLine(delta);
        if (world.mode() == HabitatWorld.Mode.EXPLORING) exploreHintTime = Math.max(0f, exploreHintTime - Math.max(0f, delta));
        editorPanel.setBackground(stage.getKeyboardFocus() == editor
            ? (highContrastFocus ? editorFocusHighBg : editorFocusStdBg)
            : editorNormalBg);
        updateVisibleEditorGutter();
        stage.act(Math.min(delta, 0.1f));
        stage.draw();
    }

    private void clampWorkspace() {
        if (!workspacePlaced) return;
        float right = stage.getViewport().getWorldWidth() - WINDOW_MARGIN;
        float top = stage.getViewport().getWorldHeight() - HUD_SPACE;
        terminal.clampTo(WINDOW_MARGIN, DOCK_SPACE, right, top);
        missionWindow.clampTo(WINDOW_MARGIN, DOCK_SPACE, right, top);
        outputWindow.clampTo(WINDOW_MARGIN, DOCK_SPACE, right, top);
    }

    private void centerWindow(Window w) {
        float sw = stage.getViewport().getWorldWidth();
        float sh = stage.getViewport().getWorldHeight();
        w.setPosition(Math.round((sw - w.getWidth()) * 0.5f), Math.round((sh - w.getHeight()) * 0.5f));
        clampWindow(w);
    }

    /** True when LIMIT_EXCEEDED came from hitting the API call limit rather than the action limit. */
    static boolean isApiCallLimitExceeded(RunCoordinator.View view) {
        var snap = view.snapshot();
        int maxActions = view.puzzle().actionLimit();
        if (snap.actionCount() >= maxActions) return false;
        String msg = view.message();
        return (msg != null && msg.contains("API")) || snap.apiCallCount() >= view.puzzle().fixture().apiCallLimit();
    }

    private void clampWindow(Window w) {
        float sw = stage.getViewport().getWorldWidth();
        float sh = stage.getViewport().getWorldHeight();
        if (w == missionMapWindow) {
            w.setSize(Math.min(650f, Math.max(320f, sw - 24f)), Math.min(520f, Math.max(260f, sh - 24f)));
        }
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

    private static final int PIXEL = 2;

    /** Stepped pixel-art corner: these pixel cells are cut off. */
    private static boolean outsideCorner(int x, int y, int w, int h, int inset) {
        int dx = Math.min(x, w - 1 - x) - inset, dy = Math.min(y, h - 1 - y) - inset;
        return dx < 0 || dy < 0 || dx + dy < 2;
    }

    private Drawable pixelPatch(Pixmap pixmap, int left, int right, int top, int bottom) {
        Texture texture = new Texture(pixmap);
        texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        pixmap.dispose();
        ownedTextures.add(texture);
        return new NinePatchDrawable(new NinePatch(texture, left, right, top, bottom));
    }

    /** Dark metal frame, rivets and a rust seam below the title; the closed variant is only the title bar. */
    private Drawable makePixelWindow(Color fill, Color accent, boolean withBody) {
        int titleCells = (int) MarsWindow.TITLE_HEIGHT / PIXEL;
        int w = 16, h = withBody ? titleCells + 8 : titleCells;
        Color outline = Color.valueOf("0A0F18"), metal = Color.valueOf("56657C"), header = Color.valueOf("2B3648");
        Color headerLight = Color.valueOf("3B4960");
        Pixmap pm = new Pixmap(w * PIXEL, h * PIXEL, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                Color color;
                if (outsideCorner(x, y, w, h, 0)) color = Color.CLEAR;
                else if (outsideCorner(x, y, w, h, 1)) color = outline;
                else if (outsideCorner(x, y, w, h, 2)) color = metal;
                else if (y == titleCells - 2) color = accent;
                else if (y < titleCells - 2) color = y == 2 ? headerLight : header;
                else color = withBody ? fill : header;
                if (y == 4 && (x == 2 || x == w - 3)) color = accent; // Rivets
                pm.setColor(color);
                pm.fillRectangle(x * PIXEL, y * PIXEL, PIXEL, PIXEL);
            }
        }
        return withBody
            ? pixelPatch(pm, 10, 10, titleCells * PIXEL, 10)
            : pixelPatch(pm, 10, 10, 16, 8);
    }

    private Drawable makePixelBox(Color fill, Color border) {
        int cells = 8;
        Pixmap pm = new Pixmap(cells * PIXEL, cells * PIXEL, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < cells; y++) {
            for (int x = 0; x < cells; x++) {
                boolean corner = (x == 0 || x == cells - 1) && (y == 0 || y == cells - 1);
                boolean edge = x == 0 || y == 0 || x == cells - 1 || y == cells - 1;
                pm.setColor(corner ? Color.CLEAR : edge ? border : fill);
                pm.fillRectangle(x * PIXEL, y * PIXEL, PIXEL, PIXEL);
            }
        }
        return pixelPatch(pm, 4, 4, 4, 4);
    }

    /** Original 8x8 icon with a tooltip, drawn from a text pattern. */
    private Button iconButton(String name, String[] pattern, Color color, String tooltip, Button.ButtonStyle style,
                              TextTooltip.TextTooltipStyle tooltipStyle, SoundBank.Sfx sfx, Runnable action) {
        Pixmap pm = new Pixmap(8, 8, Pixmap.Format.RGBA8888);
        pm.setColor(color);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) if (pattern[y].charAt(x) == '#') pm.drawPixel(x, y);
        }
        Texture texture = new Texture(pm);
        texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        pm.dispose();
        ownedTextures.add(texture);
        Button button = new Button(style);
        button.setName(name);
        button.add(new Image(texture)).size(12f);
        button.addListener(new TextTooltip(tooltip, tooltipStyle));
        button.addListener(onAction(sfx, action));
        return button;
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

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private String progressUser() {
        return scoreBackend.getUsername();
    }

    private void loadSavedProgress() {
        String user = progressUser();
        coordinator.restoreCompleted(progressStore.loadCompleted(user));
        drafts.putAll(progressStore.loadDrafts(user));
        PuzzleDefinition current = coordinator.view().puzzle();
        if (drafts.containsKey(current)) {
            editor.setText(drafts.get(current));
        }
    }

    private void saveCurrentDraft() {
        PuzzleDefinition current = coordinator.view().puzzle();
        String code = editor.getText();
        drafts.put(current, code);
        progressStore.saveDraft(progressUser(), current, code);
    }

    /** Menyelaraskan puzzle yang sudah selesai dari server online (GET /api/scores/me) di background. */
    private void syncOnlineProgress() {
        if (disposed || !progressStore.isEnabled() || !scoreBackend.isLoggedIn()) return;
        String signedIn = progressUser();
        backendWorker.execute(() -> {
            try {
                java.util.Set<PuzzleDefinition> remote = scoreBackend.getCompletedPuzzles();
                if (remote.isEmpty()) return;
                postUi(() -> {
                    if (signedIn != null && signedIn.equals(progressUser())) {
                        coordinator.restoreCompleted(remote);
                        progressStore.saveCompleted(signedIn, coordinator.completedPuzzles());
                        syncPuzzle();
                    }
                });
            } catch (Exception ignored) {
                // Jika offline/server lambat, tetap pakai progres lokal tanpa mengganggu permainan.
            }
        });
    }

    @Override
    public void dispose() {
        saveCurrentDraft();
        disposed = true;
        pendingUiUpdates.clear();
        backendWorker.shutdownNow();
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
