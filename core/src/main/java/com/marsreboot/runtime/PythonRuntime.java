package com.marsreboot.runtime;

import com.badlogic.gdx.utils.JsonValue;
import com.marsreboot.robot.RobotSimulation;
import com.marsreboot.robot.MoveCommand;
import com.marsreboot.robot.HarvestCommand;
import com.marsreboot.robot.WaterCommand;
import com.marsreboot.robot.PlantCommand;
import com.marsreboot.robot.ActivateCommand;
import com.marsreboot.robot.RobotCommand;
import com.marsreboot.robot.RobotSimulation.Snapshot;
import com.marsreboot.runtime.RunCoordinator.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static com.marsreboot.runtime.RuntimeProtocol.*;

/** One isolated CPython process per run. Isolation is lifecycle separation, not a security sandbox. */
public final class PythonRuntime implements Bridge {
    /** Extra sensor calls still run and count; they are only left out of the replay. */
    private static final int MAX_REPLAY_SENSORS = 64;
    private final Path executable;
    private final long startupMillis, computeMillis;
    public PythonRuntime(Path executable) { this(executable, 15_000, 5_000); }
    public PythonRuntime(Path executable, long startupMillis, long computeMillis) {
        this.executable = executable.toAbsolutePath(); this.startupMillis = startupMillis; this.computeMillis = computeMillis;
    }
    public static PythonRuntime bundled() {
        String configured = System.getProperty("mars.pythonDir");
        if (configured != null) {
            Path configuredPython = Path.of(configured, "python.exe");
            if (Files.isRegularFile(configuredPython)) {
                return new PythonRuntime(configuredPython);
            }
        }
        try {
            Path location = Path.of(PythonRuntime.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            if (Files.isRegularFile(location)) {
                // Paket jadi menyimpan Python di samping JAR. Saat dijalankan dari IntelliJ,
                // JAR core ada di core/build/libs dan runtime berada di root proyek/build.
                Path packagedPython = location.getParent().resolve("runtime/python/python.exe");
                if (Files.isRegularFile(packagedPython)) return new PythonRuntime(packagedPython);
            }
            // IntelliJ/direct launch: derive the repo from compiled classes, never from PATH.
            for (Path base = location; base != null; base = base.getParent()) {
                if (Files.isRegularFile(base.resolve("settings.gradle"))) {
                    return new PythonRuntime(base.resolve("build/python/windows-x64/python.exe"));
                }
            }
            throw new IOException("Jalankan preparePython dan tentukan -Dmars.pythonDir untuk lokasi build khusus.");
        } catch (Exception error) { throw new IllegalStateException("Lokasi runtime tidak ditemukan.", error); }
    }

    @Override public Execution execute(String source, long generation, AtomicBoolean cancelled, Runnable readyCallback) {
        return execute(PuzzleDefinition.ONE,source,generation,cancelled,readyCallback);
    }
    @Override public Bridge forPuzzle(PuzzleDefinition puzzle) { return (s,g,c,r) -> execute(puzzle,s,g,c,r); }
    public Execution execute(PuzzleDefinition puzzle, String source, long generation, AtomicBoolean cancelled, Runnable readyCallback) {
        if (puzzle.scenarioCount() == 1) return executeScenario(puzzle,0,source,generation,cancelled,readyCallback);
        List<Scenario> scenarios = new ArrayList<>();
        Output output = new Output();
        Execution last = null;
        int totalActions = 0, totalWater = 0;
        for (int index = 0; index < puzzle.scenarioCount(); index++) {
            last = executeScenario(puzzle,index,source,generation,cancelled,readyCallback);
            // Keep one bounded output log for the run, not one full log per scenario.
            scenarios.add(new Scenario(puzzle.scenarioId(index),new Execution(last.status(),last.snapshot(),last.trace(),"",last.message(),last.reusable(),List.of(),last.steps())));
            output.append("[" + puzzle.scenarioId(index) + "]\n" + last.output());
            totalActions += last.snapshot().actionCount(); totalWater += last.snapshot().waterUsed();
            if (last.status() != Status.SUCCESS || cancelled.get() || !last.reusable()) break;
        }
        Status status = cancelled.get() ? Status.STOPPED : last.status();
        String message = status == Status.SUCCESS
            ? (puzzle.scenarioCount() == 2 ? "Kedua" : "Semua " + puzzle.scenarioCount())
                + " skenario lulus: total " + totalActions + " aksi, " + totalWater + " unit air."
            : scenarios.getLast().id() + ": " + last.message();
        return new Execution(status,last.snapshot(),List.of(),output.text(),message,last.reusable(),scenarios);
    }
    private Execution executeScenario(PuzzleDefinition puzzle,int scenarioIndex,String source,long generation,AtomicBoolean cancelled,Runnable readyCallback) {
        RobotSimulation simulation = new RobotSimulation(puzzle.fixture(scenarioIndex));

        List<Snapshot> trace = new ArrayList<>();
        List<ReplayStep> steps = new ArrayList<>();
        int replaySensors = 0;
        long sourceLines = source.lines().count();
        Output output = new Output();
        Process process = null;
        Path scratch = null;
        ScheduledExecutorService watchdog = null;
        Thread stderrThread = null;
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        AtomicBoolean timedOut = new AtomicBoolean();
        boolean reusable = true;
        AtomicLong deadline = new AtomicLong(System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(startupMillis));
        Status status = Status.ERROR;
        String message = "Runtime belum siap.";
        boolean normal = false;
        try {
            if (cancelled.get()) return new Execution(Status.STOPPED,simulation.snapshot(),List.of(),"","Percobaan dihentikan.");
            if (source.getBytes(StandardCharsets.UTF_8).length > 16 * 1024) throw new IOException("Source melebihi 16 KiB.");
            if (!Files.isRegularFile(executable)) {
                throw new IOException("Python bundel tidak ditemukan di " + executable + ". Jalankan task preparePython.");
            }
            scratch = Files.createTempDirectory("mars-p1-");
            Path runner = scratch.resolve("runner.py");
            try (InputStream resource = PythonRuntime.class.getResourceAsStream("/python/runner.py")) {
                if (resource == null) throw new IOException("Runner Python tidak ada dalam resource game.");
                Files.copy(resource, runner);
            }
            ProcessBuilder builder = new ProcessBuilder(executable.toString(), "-I", "-X", "utf8", "-u", "-B", runner.toString());
            builder.directory(scratch.toFile());
            Map<String,String> environment = builder.environment(); environment.clear();
            for (String key : List.of("SystemRoot", "WINDIR")) {
                String value = System.getenv(key); if (value != null) environment.put(key, value);
            }
            environment.put("TEMP", scratch.toString()); environment.put("TMP", scratch.toString());
            process = builder.start();
            Process child = process;
            stderrThread = new Thread(() -> {
                try (InputStream stream = child.getErrorStream()) {
                    for (int value; (value = stream.read()) != -1;) if (stderr.size() < 8192) stderr.write(value);
                } catch (IOException ignored) { /* Closing pipes is part of cancellation. */ }
            }, "mars-python-stderr");
            stderrThread.setDaemon(true); stderrThread.start();
            watchdog = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r,"mars-python-watchdog"); t.setDaemon(true); return t;
            });
            watchdog.scheduleWithFixedDelay(() -> {
                if (!child.isAlive()) return;
                if (cancelled.get() || System.nanoTime() >= deadline.get()) {
                    if (!cancelled.get()) timedOut.set(true);
                    terminate(child);
                }
            }, 0, 20, TimeUnit.MILLISECONDS);
            RuntimeProtocol protocol = new RuntimeProtocol(generation,puzzle.scenarioId(scenarioIndex));
            JsonValue start = object(); start.addChild("source",new JsonValue(source));
            write(process, protocol.encode("start",start), 128 * 1024);
            boolean ready = false, ended = false;
            long requestId = 0;
            InputStream input = new BufferedInputStream(process.getInputStream());
            for (String line; (line = readLine(input,16 * 1024)) != null;) {
                if (cancelled.get() || timedOut.get()) break;
                JsonValue frame = protocol.decode(line), payload = frame.get("payload");
                String type = string(frame,"type");
                if (ended) throw new IOException("Frame setelah akhir program.");
                if (!ready && !type.equals("ready")) throw new IOException("Ready belum diterima.");
                switch (type) {
                    case "ready" -> {
                        if (ready) throw new IOException("Ready ganda.");
                        ready = true; deadline.set(System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(computeMillis)); readyCallback.run();
                    }
                    case "request" -> {
                        if (integer(payload,"requestId") != ++requestId) throw new IOException("Request ID tidak berurutan.");
                        JsonValue args = required(payload,"args");
                        if (!args.isArray()) throw new IOException("Argumen bukan array.");
                        String name = string(payload,"name");
                        int arity = name.equals("move") ? 1 : name.equals("is_blocked") ? 2 : 0;
                        if (args.size != arity) throw new IOException("Jumlah argumen API tidak sah.");
                        JsonValue result = null;
                        RobotCommand command = null;
                        switch (name) {
                            case "move" -> {
                                if (!args.get(0).isString()) throw new IOException("Arah harus string.");
                                command = new MoveCommand(args.get(0).asString());
                            }
                            case "harvest", "can_harvest" -> {
                                if (puzzle.planting() || puzzle.activating()) throw new IOException("API panen tidak tersedia pada P6-P9.");
                                if (name.equals("harvest")) command = new HarvestCommand();
                                else result = new JsonValue(simulation.canHarvest());
                            }
                            case "water", "needs_water" -> {
                                if (!puzzle.watering()) throw new IOException("API air hanya tersedia pada puzzle irigasi.");
                                if (name.equals("water")) command = new WaterCommand();
                                else result = new JsonValue(simulation.needsWater());
                            }
                            case "plant", "can_plant" -> {
                                if (!puzzle.planting()) throw new IOException("API tanam hanya tersedia pada puzzle tanam (P6).");
                                if (name.equals("plant")) command = new PlantCommand();
                                else result = new JsonValue(simulation.canPlant());
                            }
                            case "activate" -> {
                                if (!puzzle.activating()) throw new IOException("activate() hanya tersedia pada puzzle P7-P9.");
                                command = new ActivateCommand();
                            }
                            case "get_targets" -> {
                                if (!puzzle.activating()) throw new IOException("get_targets() hanya tersedia pada puzzle P7-P9.");
                                result = new JsonValue(JsonValue.ValueType.array);
                                for (var target : simulation.getTargets()) {
                                    JsonValue pair = new JsonValue(JsonValue.ValueType.array);
                                    pair.addChild(new JsonValue((long) target.x())); pair.addChild(new JsonValue((long) target.y()));
                                    result.addChild(pair);
                                }
                            }
                            case "is_blocked" -> {
                                if (!puzzle.mapSensor()) throw new IOException("is_blocked() hanya tersedia pada puzzle P9.");
                                if (!args.get(0).isLong() || !args.get(1).isLong()) throw new IOException("is_blocked(x, y) butuh dua bilangan bulat.");
                                result = new JsonValue(simulation.isBlocked((int) args.get(0).asLong(), (int) args.get(1).asLong()));
                            }
                            case "get_pos" -> {
                                var position = simulation.getPos(); result = new JsonValue(JsonValue.ValueType.array);
                                result.addChild(new JsonValue((long)position.x())); result.addChild(new JsonValue((long)position.y()));
                            }
                            default -> throw new IOException("API tidak tersedia: " + name);
                        }
                        if (command != null) {
                            result = new JsonValue(command.execute(simulation));
                            if (trace.size() >= 256) { status = Status.LIMIT_EXCEEDED; throw new IOException("Trace penuh."); }
                            Snapshot acted = simulation.snapshot();
                            trace.add(acted); steps.add(new ReplayStep(acted,replayLine(payload,sourceLines),true));
                        } else if (replaySensors < MAX_REPLAY_SENSORS) {
                            replaySensors++;
                            steps.add(new ReplayStep(simulation.snapshot(),replayLine(payload,sourceLines),false));
                        }
                        JsonValue response = object(); response.addChild("requestId",new JsonValue(requestId));
                        response.addChild("ok",new JsonValue(true)); response.addChild("value",result);
                        write(process, protocol.encode("response",response), 16 * 1024);
                    }
                    case "output" -> output.append(string(payload,"text"));
                    case "output_truncated" -> output.truncate();
                    case "error" -> {
                        String detail = string(payload,"message");
                        JsonValue errorLine = payload.get("line");
                        message = (errorLine != null && errorLine.isLong() ? "Baris " + errorLine.asLong() + ": " : "") + detail;
                        ended = true;
                    }
                    case "finished" -> { ended = true; normal = true; }
                    default -> throw new IOException("Jenis frame tidak dikenal: " + type);
                }
            }
            if (!process.waitFor(1500,TimeUnit.MILLISECONDS)) throw new IOException("Proses tidak selesai setelah EOF.");
            if (normal && process.exitValue() == 0 && !cancelled.get() && !timedOut.get()) {
                Snapshot finalState = simulation.finish(puzzle.evaluationStrategy());
                status = finalState.outcome() == RobotSimulation.Outcome.SUCCESS ? Status.SUCCESS : Status.INCOMPLETE;
                message = finalState.message();
            } else if (normal && process.exitValue() != 0) {
                message = "Proses keluar dengan kode " + process.exitValue() + "; hasil tidak diterima.";
            } else if (!ended && !cancelled.get() && !timedOut.get()) {
                message = "Runtime berhenti tanpa hasil normal.";
            }
        } catch (Exception error) {
            message = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
            if (simulation.snapshot().outcome() == RobotSimulation.Outcome.LIMIT_EXCEEDED) status = Status.LIMIT_EXCEEDED;
        } finally {
            if (process != null) terminate(process);
            if (watchdog != null) watchdog.shutdownNow();
            if (stderrThread != null) try { stderrThread.join(1000); } catch (InterruptedException error) { Thread.currentThread().interrupt(); }
            if (process != null && process.isAlive()) { reusable = false; status = Status.ERROR; message = "Proses Python belum berhenti. Tutup game sebelum mencoba lagi."; }
            if (process != null) {
                for (Closeable stream : List.of(process.getInputStream(), process.getErrorStream(), process.getOutputStream())) {
                    try { stream.close(); } catch (IOException ignored) { }
                }
            }
            // Only files created by this invocation; never recurse over a player-controlled directory.
            if (scratch != null) {
                try { Files.deleteIfExists(scratch.resolve("runner.py")); Files.deleteIfExists(scratch); } catch (IOException ignored) { }
            }
        }
        if (cancelled.get()) { status = Status.STOPPED; message = "Percobaan dihentikan."; }
        else if (timedOut.get()) { status = Status.TIMEOUT; message = "Batas waktu Python terlampaui; periksa kondisi berhenti loop."; }
        if (!reusable) { status = Status.ERROR; message = "Proses Python belum berhenti. Tutup game sebelum mencoba lagi."; }
        if (status == Status.ERROR && stderr.size() > 0) message += "\n" + stderr.toString(StandardCharsets.UTF_8);
        return new Execution(status,simulation.snapshot(),trace,output.text(),message,reusable,List.of(),steps);
    }

    /** The optional line only drives highlighting; unusable values never affect simulation or scoring. */
    private static int replayLine(JsonValue payload, long sourceLines) {
        JsonValue line = payload.get("line");
        if (line == null || !line.isLong()) return 0;
        long value = line.asLong();
        return value >= 1 && value <= sourceLines ? (int) value : 0;
    }

    private static void write(Process process, String frame, int limit) throws IOException {
        byte[] bytes = (frame + "\n").getBytes(StandardCharsets.UTF_8);
        if (bytes.length > limit) throw new IOException("Frame kirim melebihi batas.");
        process.getOutputStream().write(bytes); process.getOutputStream().flush();
    }
    private static void terminate(Process process) {
        if (!process.isAlive()) return;
        try {
            process.destroy();
            if (!process.waitFor(500,TimeUnit.MILLISECONDS)) { process.destroyForcibly(); process.waitFor(1000,TimeUnit.MILLISECONDS); }
        } catch (InterruptedException error) { process.destroyForcibly(); Thread.currentThread().interrupt(); }
    }

    /** A second host-side cap, since transport data cannot be trusted to enforce its own limits. */
    private static final class Output {
        private final StringBuilder text = new StringBuilder();
        private int bytes, lines;
        private boolean truncated;
        void append(String value) {
            if (truncated) return;
            for (int i = 0; i < value.length();) {
                int cp = value.codePointAt(i); String character = new String(Character.toChars(cp));
                int size = character.getBytes(StandardCharsets.UTF_8).length;
                if (bytes + size > 8192 || lines >= 64) { truncate(); return; }
                text.append(character); bytes += size; if (cp == '\n') lines++; i += Character.charCount(cp);
            }
        }
        void truncate() { if (!truncated) { truncated = true; text.append("\n[Output dipotong pada batas.]\n"); } }
        String text() { return text.toString(); }
    }
}
