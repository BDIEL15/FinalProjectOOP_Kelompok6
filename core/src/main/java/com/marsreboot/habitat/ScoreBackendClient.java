package com.marsreboot.habitat;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import com.marsreboot.runtime.PuzzleDefinition;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Menghubungkan game ke API akun dan skor (lokal maupun server online). */
public class ScoreBackendClient {

    private static final String DEFAULT_SERVER = "http://127.0.0.1:8081";

    private final String serverUrl;
    private final HttpClient httpClient;
    private final JsonReader jsonReader = new JsonReader();
    private final Json json = new Json();
    private final Object requestLock = new Object();

    private String csrfHeader;
    private String csrfToken;
    private volatile String username;

    public ScoreBackendClient() {
        this(resolveServerUrl());
    }

    public ScoreBackendClient(String serverUrl) {
        this.serverUrl = normalizeServerUrl(serverUrl);

        // Backend meminta JSON standar dengan nama field dalam tanda kutip.
        json.setOutputType(JsonWriter.OutputType.json);

        CookieManager cookies = new CookieManager();
        cookies.setCookiePolicy(CookiePolicy.ACCEPT_ALL);

        httpClient = HttpClient.newBuilder()
                .cookieHandler(cookies)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public String getServerUrl() {
        return serverUrl;
    }

    /**
     * Urutan pencarian alamat server:
     * 1. JVM property (-Dmars.backendUrl=https://...)
     * 2. Environment variable (MARS_BACKEND_URL)
     * 3. File opsional backend-url.txt (di folder game / assets)
     * 4. Default lokal http://127.0.0.1:8081
     */
    static String resolveServerUrl() {
        String configured = firstNonBlank(
                System.getProperty("mars.backendUrl"),
                System.getenv("MARS_BACKEND_URL"),
                readUrlFile(Path.of("backend-url.txt")),
                readUrlFile(Path.of("assets", "backend-url.txt")),
                readUrlResource("/backend-url.txt")
        );
        return normalizeServerUrl(configured == null ? DEFAULT_SERVER : configured);
    }

    private static String firstNonBlank(String... candidates) {
        for (String value : candidates) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private static String readUrlFile(Path file) {
        try {
            if (!Files.isRegularFile(file)) {
                return null;
            }
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                    return trimmed;
                }
            }
        } catch (IOException ignored) {
            // File opsional tidak terbaca -> lanjut ke fallback berikutnya.
        }
        return null;
    }

    private static String readUrlResource(String resourcePath) {
        try (var stream = ScoreBackendClient.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                return null;
            }
            String content = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            for (String line : content.split("\\R")) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                    return trimmed;
                }
            }
        } catch (IOException ignored) {
            // Resource opsional tidak terbaca -> lanjut ke fallback berikutnya.
        }
        return null;
    }

    private static String normalizeServerUrl(String url) {
        String clean = (url == null || url.isBlank()) ? DEFAULT_SERVER : url.trim();
        while (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        return clean;
    }

    public String getUsername() {
        return username;
    }

    public boolean isLoggedIn() {
        return username != null;
    }

    /** Membuat akun baru. Setelah daftar, pemain masih perlu menekan tombol Masuk. */
    public void register(String newUsername, String password) throws IOException, InterruptedException {
        synchronized (requestLock) {
            getCsrfToken();

            AccountRequest account = new AccountRequest(newUsername, password);
            send("POST", "/api/auth/register", toJson(account));
        }
    }

    /** Login dan simpan cookie sesi agar permintaan skor dikenali sebagai akun ini. */
    public void login(String accountUsername, String password) throws IOException, InterruptedException {
        synchronized (requestLock) {
            getCsrfToken();

            AccountRequest account = new AccountRequest(accountUsername, password);
            send("POST", "/api/auth/login", toJson(account));
            username = accountUsername;

            // Server mengganti token CSRF setelah login, jadi game mengambil token baru.
            getCsrfToken();
        }
    }

    /** Mengirim hasil satu puzzle yang berhasil diselesaikan (default P1). */
    public void submitScore(String submissionId, int actionCount) throws IOException, InterruptedException {
        submitScore(submissionId, PuzzleDefinition.ONE, actionCount, 0);
    }

    /** Mengirim hasil puzzle (termasuk total aksi & air untuk puzzle multi-skenario). */
    public void submitScore(String submissionId, PuzzleDefinition puzzle, int actionCount, int waterUsed)
            throws IOException, InterruptedException {
        synchronized (requestLock) {
            ScoreRequestBody score = new ScoreRequestBody(
                    submissionId,
                    puzzleId(puzzle),
                    fixtureVersion(puzzle),
                    actionCount,
                    waterUsed
            );
            send("POST", "/api/scores", toJson(score));
        }
    }

    /** Mengambil skor terbaik akun untuk puzzle P1. */
    public Integer getBestScore() throws IOException, InterruptedException {
        return getBestScore(PuzzleDefinition.ONE);
    }

    /** Mengambil skor terbaik akun untuk puzzle yang dipilih. */
    public Integer getBestScore(PuzzleDefinition puzzle) throws IOException, InterruptedException {
        synchronized (requestLock) {
            String path = "/api/scores/me/best?puzzleId=" + puzzleId(puzzle)
                    + "&rulesVersion=v1&fixtureVersion=" + fixtureVersion(puzzle);
            String response = send("GET", path, null);
            JsonValue scores = jsonReader.parse(response);

            if (scores.size == 0) {
                return null;
            }

            return scores.get(0).getInt("score");
        }
    }

    /** Mengambil daftar puzzle yang sudah pernah diselesaikan akun ini di server. */
    public java.util.Set<PuzzleDefinition> getCompletedPuzzles() throws IOException, InterruptedException {
        synchronized (requestLock) {
            String response = send("GET", "/api/scores/me", null);
            JsonValue scores = jsonReader.parse(response);
            java.util.Set<PuzzleDefinition> completed = java.util.EnumSet.noneOf(PuzzleDefinition.class);

            for (JsonValue entry : scores) {
                String code = entry.getString("puzzleId", "");
                for (PuzzleDefinition puzzle : PuzzleDefinition.values()) {
                    if (puzzle.code().equalsIgnoreCase(code)) {
                        completed.add(puzzle);
                        break;
                    }
                }
            }

            return completed;
        }
    }

    /** Mengambil daftar 10 pemain terbaik untuk puzzle P1. */
    public List<String> getLeaderboard() throws IOException, InterruptedException {
        return getLeaderboard(PuzzleDefinition.ONE);
    }

    /** Mengambil daftar 10 pemain terbaik untuk puzzle yang dipilih. */
    public List<String> getLeaderboard(PuzzleDefinition puzzle) throws IOException, InterruptedException {
        synchronized (requestLock) {
            String path = "/api/scores/leaderboard?puzzleId=" + puzzleId(puzzle)
                    + "&rulesVersion=v1&fixtureVersion=" + fixtureVersion(puzzle);
            JsonValue entries = jsonReader.parse(send("GET", path, null));
            List<String> rows = new ArrayList<>();

            for (JsonValue entry : entries) {
                rows.add(entry.getInt("rank") + ".  "
                        + entry.getString("username") + "  —  "
                        + entry.getInt("score") + " aksi");
            }

            return rows;
        }
    }

    public static String puzzleId(PuzzleDefinition puzzle) {
        return puzzle.code();
    }

    public static String fixtureVersion(PuzzleDefinition puzzle) {
        return puzzle.scenarioId();
    }

    public static String errorMessage(Throwable error) {
        if (error == null || error.getMessage() == null || error.getMessage().isBlank()) {
            return "Tidak dapat terhubung ke server.";
        }
        return error.getMessage();
    }

    /** Mengakhiri sesi akun yang sedang dipakai game. */
    public void logout() throws IOException, InterruptedException {
        synchronized (requestLock) {
            getCsrfToken();
            send("POST", "/api/auth/logout", "{}");
            username = null;
            csrfHeader = null;
            csrfToken = null;
        }
    }

    private void getCsrfToken() throws IOException, InterruptedException {
        String response = send("GET", "/api/csrf", null);
        JsonValue tokenInfo = jsonReader.parse(response);
        csrfHeader = tokenInfo.getString("headerName");
        csrfToken = tokenInfo.getString("token");
    }

    private String send(String method, String path, String jsonBody)
            throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + path))
                .timeout(Duration.ofSeconds(15));

        if ("GET".equals(method)) {
            request.GET();
        } else {
            request.header("Content-Type", "application/json");

            if (csrfHeader != null && csrfToken != null) {
                request.header(csrfHeader, csrfToken);
            }

            request.method(method, HttpRequest.BodyPublishers.ofString(jsonBody));
        }

        HttpResponse<String> response = httpClient.send(
                request.build(),
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException(readErrorMessage(response.body(), response.statusCode()));
        }

        return response.body();
    }

    private String toJson(Object value) {
        return json.toJson(value);
    }

    private static class AccountRequest {
        public String username;
        public String password;

        AccountRequest(String username, String password) {
            this.username = username;
            this.password = password;
        }
    }

    private static class ScoreRequestBody {
        public String submissionId;
        public String puzzleId;
        public String rulesVersion = "v1";
        public String fixtureVersion;
        public int score;
        public MetricRequest metrics;

        ScoreRequestBody(String submissionId, String puzzleId, String fixtureVersion, int actionCount, int waterUsed) {
            this.submissionId = submissionId;
            this.puzzleId = puzzleId;
            this.fixtureVersion = fixtureVersion;
            this.score = actionCount;
            this.metrics = new MetricRequest(actionCount, waterUsed);
        }
    }

    private static class MetricRequest {
        public int actionCount;
        public int waterUsed;

        MetricRequest(int actionCount, int waterUsed) {
            this.actionCount = actionCount;
            this.waterUsed = waterUsed;
        }
    }

    private String readErrorMessage(String responseBody, int statusCode) {
        try {
            JsonValue error = jsonReader.parse(responseBody);
            return error.getString("message", "Permintaan gagal (HTTP " + statusCode + ")");
        } catch (RuntimeException ignored) {
            return "Permintaan gagal (HTTP " + statusCode + ")";
        }
    }
}
