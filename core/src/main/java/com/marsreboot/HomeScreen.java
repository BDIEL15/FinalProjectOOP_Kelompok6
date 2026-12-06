package com.marsreboot;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane.ScrollPaneStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Window.WindowStyle;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.marsreboot.habitat.HabitatUi;
import com.marsreboot.habitat.ScoreBackendClient;
import com.marsreboot.runtime.PuzzleDefinition;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Halaman awal bergaya retro 8-bit Star Wars Mars untuk masuk, setelan, dan mulai misi. */
public final class HomeScreen extends ScreenAdapter implements ExitConfirmationHost {
    private static final Color CYAN = Color.valueOf("2CE8F5");
    private static final Color CYAN_DARK = Color.valueOf("0095E9");
    private static final Color REBEL_ORANGE = Color.valueOf("F27D32");
    private static final Color REBEL_GOLD = Color.valueOf("FEAE34");
    private static final Color WHITE = Color.valueOf("F8FAFC");
    private static final Color MUTED = Color.valueOf("CBD5E1");
    private static final Color DARK_TEXT = Color.valueOf("0B111E");
    private static final Color CARD_BG = Color.valueOf("0E1526DC");
    private static final Color CARD_BORDER = Color.valueOf("3A5075");
    private static final Color CARD_CORNER = Color.valueOf("2CE8F5");
    private static final Color FIELD_BG = Color.valueOf("090E1AF2");

    private final MarsRebootGame game;
    private final ScoreBackendClient scoreBackend;
    private final Stage stage = new Stage(new ExtendViewport(960f, 600f));
    private final Skin skin = new Skin(Gdx.files.internal("ui/uiskin.json"));
    private final SpriteBatch bgBatch = new SpriteBatch();
    private final ShapeRenderer bgShapes = new ShapeRenderer();
    private final List<Texture> ownedTextures = new ArrayList<>();

    private final Texture bgTexture;
    private final Texture astroTexture;
    private final Texture roverTexture;

    private final BitmapFont smallFont = loadFont("ui/ui_sans_bold.fnt", 0.36f);
    private final BitmapFont bodyFont = loadFont("ui/ui_sans.fnt", 0.48f);
    private final BitmapFont boldFont = loadFont("ui/ui_sans_bold.fnt", 0.50f);
    private final BitmapFont titleFont = loadFont("ui/ui_sans_bold.fnt", 0.78f);

    private final TextField usernameField;
    private final TextField passwordField;
    private final Label statusLabel;
    private final Label boardTitleLabel;
    private final Label boardStatusLabel;
    private final Table leaderboardRows = new Table();
    private final Map<PuzzleDefinition, TextButton> puzzleTabButtons = new EnumMap<>(PuzzleDefinition.class);
    private TextButtonStyle tabDefaultStyle;
    private TextButtonStyle tabActiveStyle;
    private PuzzleDefinition selectedBoardPuzzle = PuzzleDefinition.ONE;
    private final TextButton loginButton;
    private final TextButton registerButton;
    private final TextButton logoutButton;
    private final TextButton startButton;
    private final TextButton replayIntroButton;
    private final TextButton replayEndingButton;
    private final TextButton motionButton;
    private final TextButton contrastButton;
    private final TextButton previewButton;
    private final TextButton exitButton;
    private TextButton refreshBoardButton;
    private final ExitConfirmationDialog exitDialog;
    private final ExitConfirmationDialog titleDialog;
    private final ExecutorService backendWorker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "mars-home-backend");
        t.setDaemon(true);
        return t;
    });
    private final ConcurrentLinkedQueue<Runnable> pendingUiUpdates = new ConcurrentLinkedQueue<>();
    private volatile boolean disposed;
    private boolean accountBusy;
    private long boardRequestSeq;
    private float animTime;

    public HomeScreen(MarsRebootGame game, ScoreBackendClient scoreBackend) {
        this.game = game;
        this.scoreBackend = scoreBackend;
        HabitatUi.loadSettings();

        bgTexture = loadPixelTexture("ui/home_bg_mars.png");
        astroTexture = loadPixelTexture("habitat/astronaut_eva.png");
        roverTexture = loadPixelTexture("habitat/mars_rover.png");

        TextFieldStyle fieldStyle = new TextFieldStyle(skin.get(TextFieldStyle.class));
        fieldStyle.font = bodyFont;
        fieldStyle.fontColor = WHITE;
        fieldStyle.focusedFontColor = WHITE;
        fieldStyle.messageFont = bodyFont;
        fieldStyle.messageFontColor = Color.valueOf("7A8BA8");
        fieldStyle.background = pixelFrame(FIELD_BG, Color.valueOf("334563"), Color.valueOf("5A6988"), 8f);
        fieldStyle.focusedBackground = pixelFrame(FIELD_BG, CYAN, Color.valueOf("E8FFFF"), 8f);
        fieldStyle.disabledBackground = pixelFrame(Color.valueOf("0A0F1AC0"), Color.valueOf("233047"), Color.valueOf("233047"), 8f);

        usernameField = new TextField("", fieldStyle);
        usernameField.setMessageText("Nama akun (3-32 karakter)");
        usernameField.setMaxLength(32);
        passwordField = new TextField("", fieldStyle);
        passwordField.setMessageText("Kata sandi (minimal 8 karakter)");
        passwordField.setMaxLength(72);
        passwordField.setPasswordMode(true);
        passwordField.setPasswordCharacter('*');
        if (!scoreBackend.isLoggedIn()) {
            // Last successful login on this computer: the player only has to press Masuk.
            SavedLogin.Entry saved = game.savedLogin().load();
            usernameField.setText(saved.username());
            passwordField.setText(saved.password());
        }

        loginButton = button("Masuk", ButtonVariant.CYAN);
        registerButton = button("Daftar", ButtonVariant.SLATE);
        logoutButton = button("Keluar akun", ButtonVariant.SLATE);
        startButton = button(">> MULAI MISI <<", ButtonVariant.REBEL);
        replayIntroButton = button("Putar ulang cerita", ButtonVariant.SLATE);
        replayEndingButton = button("Putar ulang penutup", ButtonVariant.SLATE);
        motionButton = button("", ButtonVariant.SLATE);
        contrastButton = button("", ButtonVariant.SLATE);
        previewButton = button("", ButtonVariant.SLATE);
        exitButton = button("Keluar", ButtonVariant.DANGER);
        exitDialog = createExitDialog();
        titleDialog = createReturnToTitleDialog();
        exitButton.addListener(onClick(() -> titleDialog.open(stage)));

        statusLabel = label(scoreBackend.isLoggedIn()
                ? "Masuk sebagai " + scoreBackend.getUsername() + "."
                : "Status: belum masuk (main sebagai tamu).", MUTED, bodyFont);
        statusLabel.setWrap(true);
        boardTitleLabel = label("[ PAPAN SKOR P1 ]", REBEL_GOLD, boldFont);
        boardStatusLabel = label("Tekan Muat Skor untuk melihat pemain teratas.", MUTED, bodyFont);
        boardStatusLabel.setWrap(true);

        buildPage();
        refreshAccountButtons();
        refreshSettingButtons();
    }

    private enum ButtonVariant { CYAN, REBEL, SLATE, DANGER }

    /** Solid dialog frame, with the page behind it dimmed so nothing reads through. */
    private WindowStyle dialogStyle() {
        WindowStyle style = new WindowStyle(boldFont, CYAN,
                pixelFrame(Color.valueOf("0E1526FF"), CYAN, REBEL_GOLD, 12f));
        style.stageBackground = box(Color.valueOf("02040AB8"));
        return style;
    }

    private ExitConfirmationDialog createExitDialog() {
        return new ExitConfirmationDialog(
                dialogStyle(),
                new Label.LabelStyle(bodyFont, MUTED),
                buttonStyle(ButtonVariant.SLATE),
                buttonStyle(ButtonVariant.DANGER));
    }

    private ExitConfirmationDialog createReturnToTitleDialog() {
        return ExitConfirmationDialog.returnToTitle(
                () -> game.showTitle(true),
                dialogStyle(),
                new Label.LabelStyle(bodyFont, MUTED),
                buttonStyle(ButtonVariant.SLATE),
                buttonStyle(ButtonVariant.DANGER));
    }

    /** Window X / Alt+F4: confirm, then close the game. */
    @Override
    public void showExitConfirmation() {
        titleDialog.hide(null);
        exitDialog.open(stage);
    }

    private void buildPage() {
        Table root = new Table();
        root.setFillParent(true);
        root.pad(14f, 26f, 16f, 26f);
        stage.addActor(root);

        // Top 8-bit Arcade Status Bar (inspired by retro Star Wars / arcade titles)
        Table arcadeBar = new Table();
        arcadeBar.add(label("1UP  •  OUTPOST MARS-06", REBEL_GOLD, smallFont)).left().expandX();
        arcadeBar.add(label("SISTEM: ONLINE", CYAN, smallFont)).right().padRight(14f);
        arcadeBar.add(exitButton).right().width(94f).height(30f);
        root.add(arcadeBar).growX().padBottom(8f).row();

        // Hero Header Banner with Astronaut + Rover Sprites & Retro Title
        Table heroBanner = new Table();
        heroBanner.setBackground(pixelFrame(Color.valueOf("0E1526CC"), Color.valueOf("3A5075"), REBEL_ORANGE, 10f));
        heroBanner.pad(10f, 16f, 10f, 16f);

        Table titleBlock = new Table();
        titleBlock.add(label("MARS REBOOT", CYAN, titleFont)).left().row();
        Image accentLine = new Image(box(REBEL_ORANGE));
        titleBlock.add(accentLine).width(190f).height(3f).left().padTop(2f).padBottom(4f).row();
        titleBlock.add(label("Pulihkan habitat Mars, satu perintah Python pada satu waktu.", MUTED, bodyFont)).left();

        heroBanner.add(titleBlock).left().expandX();

        // Character & Rover pixel showcase badge on right of header
        if (astroTexture != null || roverTexture != null) {
            Table crewBadge = new Table();
            crewBadge.setBackground(pixelFrame(Color.valueOf("1A121EE0"), REBEL_ORANGE, REBEL_GOLD, 6f));
            crewBadge.pad(4f, 10f, 4f, 10f);
            if (astroTexture != null) {
                Image astroImg = new Image(new TextureRegionDrawable(new TextureRegion(astroTexture)));
                astroImg.setScaling(Scaling.fit);
                crewBadge.add(astroImg).size(42f, 48f).padRight(8f);
            }
            if (roverTexture != null) {
                Image roverImg = new Image(new TextureRegionDrawable(new TextureRegion(roverTexture)));
                roverImg.setScaling(Scaling.fit);
                crewBadge.add(roverImg).size(50f, 44f);
            }
            heroBanner.add(crewBadge).right();
        }
        root.add(heroBanner).growX().padBottom(12f).row();

        // Main two-column retro cards
        Table main = new Table();
        main.add(makeAccountCard()).grow().minWidth(360f).padRight(14f);
        main.add(makeLeaderboardCard()).grow().minWidth(360f);
        root.add(main).grow().row();

        // Bottom Settings Dock
        Table settings = new Table();
        settings.setBackground(pixelFrame(CARD_BG, CARD_BORDER, CARD_CORNER, 8f));
        settings.pad(8f, 12f, 8f, 12f);
        settings.add(label("SETELAN", REBEL_GOLD, boldFont)).left().padRight(12f);
        settings.add(motionButton).growX().height(32f).padRight(8f);
        settings.add(contrastButton).growX().height(32f).padRight(8f);
        settings.add(previewButton).growX().height(32f);
        root.add(settings).growX().padTop(12f);
    }

    private Table makeAccountCard() {
        Table card = card(CYAN);
        card.add(label("[ AKUN PEMAIN ]", CYAN, boldFont)).left().growX().row();
        Label accountHint = label("Masuk untuk menyimpan skor. Belum punya akun? Isi lalu tekan Daftar.", MUTED, bodyFont);
        accountHint.setWrap(true);
        card.add(accountHint).growX().minWidth(0).left().padTop(6f).padBottom(10f).row();
        card.add(usernameField).growX().minWidth(0).height(40f).padBottom(8f).row();
        card.add(passwordField).growX().minWidth(0).height(40f).padBottom(12f).row();

        // One 2x2 grid: every account button the same width and height.
        Table accountButtons = new Table();
        accountButtons.defaults().growX().uniformX().minWidth(0).height(36f);
        accountButtons.add(loginButton).padRight(10f).padBottom(10f);
        accountButtons.add(registerButton).padBottom(10f).row();
        accountButtons.add(logoutButton).padRight(10f);
        accountButtons.add(replayIntroButton).row();
        accountButtons.add(replayEndingButton).colspan(2).padTop(10f);
        card.add(accountButtons).growX().row();

        card.add(statusLabel).growX().minWidth(0).left().padTop(10f).padBottom(10f).row();
        card.add(startButton).growX().height(44f).padBottom(6f).row();
        card.add(label("Tanpa akun? Mulai tetap bisa, skor tidak disimpan.", MUTED, bodyFont))
                .growX().minWidth(0).left();

        loginButton.addListener(onClick(this::login));
        registerButton.addListener(onClick(this::register));
        logoutButton.addListener(onClick(this::logout));
        startButton.addListener(onClick(game::startMission));
        replayIntroButton.addListener(onClick(game::replayIntro));
        replayEndingButton.addListener(onClick(() -> {
            if (game.hasSeenEnding() || game.allPuzzlesDone()) game.replayEnding();
        }));
        motionButton.addListener(onClick(() -> {
            HabitatUi.setReducedMotion(!HabitatUi.isReducedMotion());
            refreshSettingButtons();
        }));
        contrastButton.addListener(onClick(() -> {
            HabitatUi.setHighContrastFocus(!HabitatUi.isHighContrastFocus());
            refreshSettingButtons();
        }));
        previewButton.addListener(onClick(() -> {
            HabitatUi.setOutpostRestored(!HabitatUi.isOutpostRestored());
            refreshSettingButtons();
        }));
        return card;
    }

    private Table makeLeaderboardCard() {
        Table card = card(REBEL_ORANGE);
        Table titleRow = new Table();
        titleRow.add(boardTitleLabel).growX().left();
        refreshBoardButton = button("Muat Skor", ButtonVariant.CYAN);
        refreshBoardButton.addListener(onClick(this::loadLeaderboard));
        titleRow.add(refreshBoardButton).width(112f).height(30f).right();
        card.add(titleRow).growX().row();

        tabDefaultStyle = buttonStyle(ButtonVariant.SLATE);
        tabActiveStyle = buttonStyle(ButtonVariant.CYAN);

        Table puzzleTabs = new Table();
        puzzleTabs.left().padBottom(4f);
        PuzzleDefinition[] puzzles = PuzzleDefinition.values();
        for (int i = 0; i < puzzles.length; i++) {
            PuzzleDefinition puzzle = puzzles[i];
            TextButton tab = new TextButton(puzzle.code(),
                    puzzle == selectedBoardPuzzle ? tabActiveStyle : tabDefaultStyle);
            tab.addListener(onClick(() -> {
                selectedBoardPuzzle = puzzle;
                boardTitleLabel.setText("[ PAPAN SKOR " + puzzle.code() + " ]");
                refreshBoardTabs();
                loadLeaderboard();
            }));
            puzzleTabButtons.put(puzzle, tab);
            puzzleTabs.add(tab).width(56f).height(28f).padRight(i < puzzles.length - 1 ? 6f : 0f);
        }

        ScrollPaneStyle tabScrollStyle = new ScrollPaneStyle();
        tabScrollStyle.hScroll = solidBar(Color.valueOf("152033"), 16f, 6f);
        tabScrollStyle.hScrollKnob = solidBar(Color.valueOf("2CE8F5AA"), 32f, 6f);

        ScrollPane tabScroll = new ScrollPane(puzzleTabs, tabScrollStyle);
        tabScroll.setScrollingDisabled(false, true);
        tabScroll.setFadeScrollBars(false);
        tabScroll.setOverscroll(false, false);
        tabScroll.addListener(new InputListener() {
            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                float delta = Math.abs(amountX) > 0f ? amountX : amountY;
                tabScroll.setScrollX(tabScroll.getScrollX() + delta * 62f);
                return true;
            }
        });

        TextButton prevTabButton = button("<", ButtonVariant.SLATE);
        TextButton nextTabButton = button(">", ButtonVariant.SLATE);
        prevTabButton.addListener(onClick(() -> tabScroll.setScrollX(tabScroll.getScrollX() - 124f)));
        nextTabButton.addListener(onClick(() -> tabScroll.setScrollX(tabScroll.getScrollX() + 124f)));

        Table tabBar = new Table();
        tabBar.add(prevTabButton).width(28f).height(28f).top().padRight(6f);
        tabBar.add(tabScroll).growX().minWidth(0f).height(38f);
        tabBar.add(nextTabButton).width(28f).height(28f).top().padLeft(6f);
        card.add(tabBar).growX().minWidth(0f).padTop(8f).row();

        card.add(label("10 skor terbaik • jumlah aksi paling sedikit menang", MUTED, bodyFont))
                .growX().left().padTop(6f).padBottom(8f).row();

        leaderboardRows.top().left();
        leaderboardRows.add(boardStatusLabel).growX().minWidth(0).left().pad(8f).row();
        ScrollPane list = new ScrollPane(leaderboardRows, skin);
        list.setFadeScrollBars(false);
        Table listFrame = new Table();
        listFrame.setBackground(pixelFrame(FIELD_BG, Color.valueOf("2A3A54"), Color.valueOf("4B6185"), 6f));
        listFrame.add(list).grow();
        card.add(listFrame).grow().minHeight(180f);
        return card;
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

    private void login() {
        if (accountBusy || disposed) return;
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Isi nama akun dan kata sandi dulu.");
            return;
        }

        accountBusy = true;
        refreshAccountButtons();
        statusLabel.setText("Menghubungi server untuk masuk...");
        backendWorker.execute(() -> signIn(username, password, "Berhasil masuk sebagai ", "Gagal masuk: "));
    }

    /**
     * Runs on the backend worker: logs in, then asks the server whether this account has played
     * before (it then skips the intro). Mulai Misi stays locked until this finishes, so the mission
     * never starts as a guest halfway through a login.
     */
    private void signIn(String username, String password, String successText, String failureText) {
        try {
            scoreBackend.login(username, password);
        } catch (Exception error) {
            postUi(() -> {
                accountBusy = false;
                statusLabel.setText(failureText + ScoreBackendClient.errorMessage(error));
                refreshAccountButtons();
            });
            return;
        }
        String signedIn = scoreBackend.getUsername();
        boolean hasProgress = false;
        try {
            hasProgress = !scoreBackend.getCompletedPuzzles().isEmpty();
        } catch (Exception progressError) {
            // Unknown progress: the per-account flag on this device decides.
        }
        boolean playedBefore = hasProgress;
        postUi(() -> {
            game.recordAccountProgress(signedIn, playedBefore);
            game.savedLogin().remember(signedIn, password);
            accountBusy = false;
            passwordField.setText("");
            statusLabel.setText(successText + signedIn + ".");
            refreshAccountButtons();
        });
    }

    private void register() {
        if (accountBusy || disposed) return;
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Isi nama akun dan kata sandi dulu.");
            return;
        }

        accountBusy = true;
        refreshAccountButtons();
        statusLabel.setText("Mendaftarkan akun...");
        backendWorker.execute(() -> {
            try {
                scoreBackend.register(username, password);
            } catch (Exception error) {
                postUi(() -> {
                    accountBusy = false;
                    statusLabel.setText("Gagal daftar: " + ScoreBackendClient.errorMessage(error));
                    refreshAccountButtons();
                });
                return;
            }
            // A new account is signed in at once, so Mulai Misi plays the intro for it.
            signIn(username, password, "Akun dibuat. Kamu masuk sebagai ", "Akun dibuat, tapi gagal masuk: ");
        });
    }

    private void logout() {
        if (accountBusy || disposed) return;
        accountBusy = true;
        refreshAccountButtons();
        statusLabel.setText("Keluar dari akun...");
        backendWorker.execute(() -> {
            try {
                scoreBackend.logout();
                postUi(() -> {
                    // Leaving the account on purpose: keep the name, forget the password.
                    game.savedLogin().forgetPassword();
                    accountBusy = false;
                    statusLabel.setText("Kamu sudah keluar dari akun.");
                    refreshAccountButtons();
                });
            } catch (Exception error) {
                postUi(() -> {
                    accountBusy = false;
                    statusLabel.setText("Gagal keluar: " + ScoreBackendClient.errorMessage(error));
                    refreshAccountButtons();
                });
            }
        });
    }

    private void loadLeaderboard() {
        if (disposed) return;
        PuzzleDefinition requestedPuzzle = selectedBoardPuzzle;
        String puzzleTag = ScoreBackendClient.puzzleId(requestedPuzzle);
        long requestSeq = ++boardRequestSeq;
        if (refreshBoardButton != null) refreshBoardButton.setDisabled(true);
        boardStatusLabel.setText("Memuat papan skor " + puzzleTag + "...");
        leaderboardRows.clearChildren();
        leaderboardRows.add(boardStatusLabel).growX().minWidth(0).left().pad(8f);
        backendWorker.execute(() -> {
            try {
                List<String> rows = scoreBackend.getLeaderboard(requestedPuzzle);
                postUi(() -> {
                    if (requestSeq != boardRequestSeq || selectedBoardPuzzle != requestedPuzzle) return;
                    if (refreshBoardButton != null) refreshBoardButton.setDisabled(false);
                    leaderboardRows.clearChildren();

                    if (rows.isEmpty()) {
                        leaderboardRows.add(label("Belum ada skor " + puzzleTag + " tersimpan.", MUTED, bodyFont))
                                .growX().left().pad(8f);
                        return;
                    }

                    int idx = 0;
                    for (String row : rows) {
                        Color rowCol = idx == 0 ? REBEL_GOLD : (idx < 3 ? CYAN : WHITE);
                        Label scoreRow = label(row, rowCol, idx == 0 ? boldFont : bodyFont);
                        leaderboardRows.add(scoreRow).growX().left().pad(6f, 8f, 6f, 8f).row();
                        idx++;
                    }
                });
            } catch (Exception error) {
                postUi(() -> {
                    if (requestSeq != boardRequestSeq || selectedBoardPuzzle != requestedPuzzle) return;
                    if (refreshBoardButton != null) refreshBoardButton.setDisabled(false);
                    boardStatusLabel.setText("Papan skor " + puzzleTag + " belum bisa dimuat: " + ScoreBackendClient.errorMessage(error));
                    leaderboardRows.clearChildren();
                    leaderboardRows.add(boardStatusLabel).growX().minWidth(0).left().pad(8f);
                });
            }
        });
    }

    private void refreshAccountButtons() {
        boolean loggedIn = scoreBackend.isLoggedIn();
        loginButton.setDisabled(loggedIn || accountBusy);
        registerButton.setDisabled(loggedIn || accountBusy);
        logoutButton.setDisabled(!loggedIn || accountBusy);
        usernameField.setDisabled(loggedIn || accountBusy);
        passwordField.setDisabled(loggedIn || accountBusy);
        // Locked while an account request runs: starting then would count as a guest.
        startButton.setDisabled(accountBusy);
        startButton.setText(accountBusy ? "Tunggu, menghubungi server..."
                : loggedIn ? ">> MULAI MISI (" + scoreBackend.getUsername() + ") <<" : ">> MULAI MISI <<");
        // The ending is a reward: it can be replayed once it was watched or every puzzle is done.
        boolean endingSeen = game.hasSeenEnding() || game.allPuzzlesDone();
        replayEndingButton.setDisabled(!endingSeen || accountBusy);
        replayEndingButton.setText(endingSeen ? "Putar ulang penutup" : "Penutup: selesaikan semua puzzle");
    }

    private void refreshSettingButtons() {
        motionButton.setText("Kurangi animasi: " + onOff(HabitatUi.isReducedMotion()));
        contrastButton.setText("Fokus kontras: " + onOff(HabitatUi.isHighContrastFocus()));
        previewButton.setText("Preview habitat: " + onOff(HabitatUi.isOutpostRestored()));
    }

    private String onOff(boolean value) {
        return value ? "AKTIF" : "MATI";
    }

    private Table card(Color cornerAccent) {
        Table table = new Table();
        table.setBackground(pixelFrame(CARD_BG, CARD_BORDER, cornerAccent, 10f));
        table.pad(16f);
        return table;
    }

    private TextButton button(String text, ButtonVariant variant) {
        return new TextButton(text, buttonStyle(variant));
    }

    private TextButtonStyle buttonStyle(ButtonVariant variant) {
        TextButtonStyle style = new TextButtonStyle(skin.get(TextButtonStyle.class));
        style.font = variant == ButtonVariant.REBEL ? boldFont : bodyFont;
        style.disabledFontColor = Color.valueOf("64748B");
        style.disabled = pixelButton(Color.valueOf("151E30"), Color.valueOf("1E293B"), Color.valueOf("0D1320"));

        switch (variant) {
            case REBEL -> {
                style.fontColor = DARK_TEXT;
                style.overFontColor = DARK_TEXT;
                style.downFontColor = DARK_TEXT;
                style.up = pixelButton(REBEL_ORANGE, REBEL_GOLD, Color.valueOf("B84523"));
                style.over = pixelButton(REBEL_GOLD, Color.valueOf("FFF0B3"), REBEL_ORANGE);
                style.down = pixelButton(Color.valueOf("C24E24"), REBEL_ORANGE, Color.valueOf("7A2C14"));
            }
            case CYAN -> {
                style.fontColor = DARK_TEXT;
                style.overFontColor = DARK_TEXT;
                style.downFontColor = DARK_TEXT;
                style.up = pixelButton(CYAN, Color.valueOf("C9FFFF"), CYAN_DARK);
                style.over = pixelButton(Color.valueOf("7BF2FF"), WHITE, CYAN);
                style.down = pixelButton(CYAN_DARK, CYAN, Color.valueOf("0B4A75"));
            }
            case DANGER -> {
                style.fontColor = WHITE;
                style.overFontColor = WHITE;
                style.downFontColor = WHITE;
                style.up = pixelButton(Color.valueOf("991B1B"), Color.valueOf("EF4444"), Color.valueOf("5C1010"));
                style.over = pixelButton(Color.valueOf("B91C1C"), Color.valueOf("F87171"), Color.valueOf("7F1D1D"));
                style.down = pixelButton(Color.valueOf("7F1D1D"), Color.valueOf("B91C1C"), Color.valueOf("450A0A"));
            }
            default -> {
                style.fontColor = WHITE;
                style.overFontColor = CYAN;
                style.downFontColor = WHITE;
                style.up = pixelButton(Color.valueOf("22314A"), Color.valueOf("476085"), Color.valueOf("131D2E"));
                style.over = pixelButton(Color.valueOf("2E4263"), CYAN, Color.valueOf("1B283D"));
                style.down = pixelButton(Color.valueOf("182336"), Color.valueOf("2E4263"), Color.valueOf("0D1421"));
            }
        }
        return style;
    }

    /** Crisp 8-bit retro panel frame with outer outline, inner border, and glowing corner pixels. */
    private Drawable pixelFrame(Color fill, Color border, Color corner, float pad) {
        int s = 16;
        Pixmap pm = new Pixmap(s, s, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        // Outer dark pixel outline
        pm.setColor(Color.valueOf("070B14"));
        pm.fillRectangle(1, 0, s - 2, s);
        pm.fillRectangle(0, 1, s, s - 2);

        // Inner pixel border
        pm.setColor(border);
        pm.fillRectangle(2, 1, s - 4, s - 2);
        pm.fillRectangle(1, 2, s - 2, s - 4);

        // Main interior fill
        pm.setColor(fill);
        pm.fillRectangle(3, 3, s - 6, s - 6);

        // Crisp 8-bit corner accent pixels (L-brackets)
        pm.setColor(corner);
        pm.fillRectangle(1, 1, 3, 2);
        pm.fillRectangle(1, 1, 2, 3);
        pm.fillRectangle(s - 4, 1, 3, 2);
        pm.fillRectangle(s - 3, 1, 2, 3);
        pm.fillRectangle(1, s - 3, 3, 2);
        pm.fillRectangle(1, s - 4, 2, 3);
        pm.fillRectangle(s - 4, s - 3, 3, 2);
        pm.fillRectangle(s - 3, s - 4, 2, 3);

        Texture tex = new Texture(pm);
        tex.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        pm.dispose();
        ownedTextures.add(tex);
        NinePatch patch = new NinePatch(tex, 5, 5, 5, 5);
        NinePatchDrawable drawable = new NinePatchDrawable(patch);
        drawable.setLeftWidth(pad);
        drawable.setRightWidth(pad);
        drawable.setTopHeight(pad * 0.6f);
        drawable.setBottomHeight(pad * 0.6f);
        return drawable;
    }

    /** Crisp 8-bit beveled arcade button with dark outline, top highlight, and bottom shadow. */
    private Drawable pixelButton(Color fill, Color hi, Color shadow) {
        int s = 14;
        Pixmap pm = new Pixmap(s, s, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();

        pm.setColor(Color.valueOf("070B14"));
        pm.fillRectangle(1, 0, s - 2, s);
        pm.fillRectangle(0, 1, s, s - 2);

        pm.setColor(fill);
        pm.fillRectangle(2, 2, s - 4, s - 4);

        pm.setColor(hi);
        pm.fillRectangle(2, 2, s - 4, 2);
        pm.fillRectangle(2, 2, 2, s - 5);

        pm.setColor(shadow);
        pm.fillRectangle(2, s - 4, s - 4, 2);
        pm.fillRectangle(s - 4, 3, 2, s - 5);

        Texture tex = new Texture(pm);
        tex.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        pm.dispose();
        ownedTextures.add(tex);
        return new NinePatchDrawable(new NinePatch(tex, 4, 4, 4, 4));
    }

    private Texture loadPixelTexture(String path) {
        FileHandle fh = Gdx.files.internal(path);
        if (!fh.exists()) fh = Gdx.files.local("assets/" + path);
        if (!fh.exists()) return null;
        Texture tex = new Texture(fh);
        tex.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        ownedTextures.add(tex);
        return tex;
    }

    private Label label(String text, Color color, BitmapFont font) {
        Label.LabelStyle style = new Label.LabelStyle(font, color);
        Label label = new Label(text, style);
        label.setAlignment(Align.left);
        return label;
    }

    private void refreshBoardTabs() {
        for (Map.Entry<PuzzleDefinition, TextButton> entry : puzzleTabButtons.entrySet()) {
            entry.getValue().setStyle(entry.getKey() == selectedBoardPuzzle ? tabActiveStyle : tabDefaultStyle);
        }
    }

    private Drawable solidBar(Color color, float minWidth, float minHeight) {
        Drawable drawable = box(color);
        drawable.setMinWidth(minWidth);
        drawable.setMinHeight(minHeight);
        return drawable;
    }

    private Drawable box(Color color) {
        return skin.newDrawable("white", color);
    }

    private BitmapFont loadFont(String path, float scale) {
        BitmapFont font = new BitmapFont(Gdx.files.internal(path));
        font.setUseIntegerPositions(false);
        font.getData().setScale(scale);
        return font;
    }

    private static ChangeListener onClick(Runnable action) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                com.marsreboot.habitat.SoundBank.play(com.marsreboot.habitat.SoundBank.Sfx.CLICK);
                action.run();
            }
        };
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        drainUiUpdates();
        float dt = Math.min(Math.max(delta, 0f), 0.1f);
        if (!HabitatUi.isReducedMotion()) {
            animTime += dt;
        }
        Gdx.gl.glClearColor(0.043f, 0.059f, 0.102f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        stage.getViewport().apply();
        float w = stage.getViewport().getWorldWidth();
        float h = stage.getViewport().getWorldHeight();

        // Draw crisp 8-bit Star Wars Mars sky & dune backdrop
        if (bgTexture != null) {
            bgBatch.setProjectionMatrix(stage.getCamera().combined);
            bgBatch.begin();
            bgBatch.setColor(Color.WHITE);
            bgBatch.draw(bgTexture, 0f, 0f, w, h);
            bgBatch.end();
        }

        // Subtle animated 8-bit twinkling stars & drifting Martian dust pixels
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        bgShapes.setProjectionMatrix(stage.getCamera().combined);
        bgShapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < 14; i++) {
            float sx = ((i * 89 + 47) % (int) Math.max(1f, w - 40f)) + 20f;
            float sy = h - 42f - ((i * 43) % 210);
            float twinkle = HabitatUi.isReducedMotion()
                    ? 0.7f
                    : (0.25f + 0.75f * Math.max(0f, (float) Math.sin(animTime * (1.8f + (i % 4) * 0.6f) + i * 1.7f)));
            bgShapes.setColor(i % 3 == 0 ? 0.17f : 0.97f, i % 3 == 0 ? 0.91f : 0.98f, 1f, twinkle * 0.85f);
            bgShapes.rect(sx, sy, 3f, 3f);
            if (twinkle > 0.72f) {
                bgShapes.rect(sx - 3f, sy, 9f, 3f);
                bgShapes.rect(sx, sy - 3f, 3f, 9f);
            }
        }
        // Gentle Martian horizon dust specks
        if (!HabitatUi.isReducedMotion()) {
            bgShapes.setColor(0.95f, 0.65f, 0.45f, 0.25f);
            for (int i = 0; i < 10; i++) {
                float dx = ((i * 110f + animTime * (22f + (i % 3) * 8f)) % Math.max(1f, w));
                float dy = 24f + (i * 19f) % 130f;
                bgShapes.rect(dx, dy, 4f, 4f);
            }
        }
        bgShapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        stage.act(dt);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void dispose() {
        disposed = true;
        pendingUiUpdates.clear();
        backendWorker.shutdownNow();
        hide();
        stage.dispose();
        skin.dispose();
        bgBatch.dispose();
        bgShapes.dispose();
        for (Texture tex : ownedTextures) {
            tex.dispose();
        }
        ownedTextures.clear();
        smallFont.dispose();
        bodyFont.dispose();
        boldFont.dispose();
        titleFont.dispose();
    }
}
