package com.marsreboot.habitat;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.marsreboot.runtime.PuzzleDefinition;
import com.marsreboot.runtime.RunCoordinator;
import com.marsreboot.runtime.RunCoordinator.Status;
import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

/**
 * Solves every puzzle while logged in to a slow server. Saving scores must never freeze the game.
 * The server is a fake one on this computer; nothing is sent to the real backend.
 */
public final class SlowServerDesktopCheck extends ApplicationAdapter {
    private static final long SERVER_DELAY_MS = 700;
    private static final long MAX_FRAME_MS = 450;
    private static Throwable failure;

    private final List<String> savedScores = new CopyOnWriteArrayList<>();
    private volatile long serverDelay;
    private HttpServer server;
    private HabitatScreen screen;
    private HabitatUi ui;
    private RunCoordinator coordinator;

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Mars - slow server check");
        config.setWindowedMode(960, 600);
        config.disableAudio(true);
        new Lwjgl3Application(new SlowServerDesktopCheck(), config);
        if (failure != null) throw new AssertionError("Slow server check failed", failure);
    }

    @Override
    public void create() {
        try {
            startServer();
            var backend = new ScoreBackendClient("http://127.0.0.1:" + server.getAddress().getPort());
            backend.login("tester", "not-a-real-password");
            screen = new HabitatScreen(backend, false);
            screen.show();
            screen.resize(960, 600);
            ui = field(screen, "ui", HabitatUi.class);
            coordinator = field(screen, "coordinator", RunCoordinator.class);
            for (int i = 0; i < 10; i++) screen.render(1f / 60f); // the first frames may load things
            check();
        } catch (Throwable t) {
            failure = t;
        }
        Gdx.app.exit();
    }

    private void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            byte[] request = exchange.getRequestBody().readAllBytes();
            try {
                Thread.sleep(serverDelay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (path.equals("/api/scores")) savedScores.add(new String(request, StandardCharsets.UTF_8));
            String body = "{}";
            if (path.equals("/api/csrf")) body = "{\"headerName\":\"X-CSRF-TOKEN\",\"token\":\"test\"}";
            else if (exchange.getRequestMethod().equals("GET")) body = "[]";
            byte[] response = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
    }

    private void check() throws Exception {
        PuzzleDefinition[] puzzles = PuzzleDefinition.values();
        serverDelay = SERVER_DELAY_MS;
        long slowest = 0;
        for (PuzzleDefinition puzzle : puzzles) {
            check(coordinator.selectPuzzle(puzzle), puzzle + " can be selected");
            check(coordinator.run(puzzle.reference()), puzzle + " starts");
            slowest = Math.max(slowest, renderUntil(() -> coordinator.view().status() == Status.SUCCESS, puzzle + " succeeds"));
            for (int i = 0; i < 3; i++) slowest = Math.max(slowest, frame());
        }
        Gdx.input.getInputProcessor().keyDown(Keys.M);
        slowest = Math.max(slowest, frame());
        System.out.println("Slowest frame: " + slowest + " ms (server delay " + SERVER_DELAY_MS + " ms).");
        check(slowest < MAX_FRAME_MS, "the server froze the game for " + slowest + " ms");

        Label status = field(ui, "backendStatusLabel", Label.class);
        renderUntil(() -> savedScores.size() == puzzles.length
            && status.getText().toString().contains("berhasil disimpan"), "every score is saved and shown as saved");
        for (int i = 0; i < puzzles.length; i++) {
            PuzzleDefinition puzzle = puzzles[i];
            JsonValue score = new JsonReader().parse(savedScores.get(i));
            check(score.getString("puzzleId").equals(ScoreBackendClient.puzzleId(puzzle)), "scores arrive in order: " + score);
            check(score.getInt("score") == puzzle.referenceActions(), "a score counts the actions of all scenarios: " + score);
            check(score.get("metrics").getInt("waterUsed") == (puzzle.watering() ? puzzle.targetCount() * puzzle.scenarioCount() : 0),
                "a score counts the water of all scenarios: " + score);
        }
        System.out.println("PASS: " + puzzles.length + " scores saved to a slow server without freezing the game.");
    }

    /** Renders until the goal is reached and returns the slowest frame in milliseconds. */
    private long renderUntil(BooleanSupplier done, String goal) throws Exception {
        long slowest = 0;
        long deadline = System.nanoTime() + 40_000_000_000L;
        while (!done.getAsBoolean()) {
            if (System.nanoTime() > deadline) throw new AssertionError("timed out: " + goal + " " + coordinator.view());
            slowest = Math.max(slowest, frame());
            Thread.sleep(5);
        }
        return slowest;
    }

    private long frame() {
        long start = System.nanoTime();
        screen.render(0.35f);
        return (System.nanoTime() - start) / 1_000_000L;
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static <T> T field(Object target, String name, Class<T> type) throws ReflectiveOperationException {
        var field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return type.cast(field.get(target));
    }

    @Override
    public void dispose() {
        if (screen != null) screen.dispose();
        if (server != null) server.stop(0);
    }
}
