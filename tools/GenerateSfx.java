import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.function.DoubleUnaryOperator;

/**
 * Generates the project-owned Mars sci-fi SFX as 16-bit mono 44.1 kHz WAV (no third-party audio).
 * Run: java tools/GenerateSfx.java assets/audio
 */
public final class GenerateSfx {
    private static final int RATE = 44100;

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "assets/audio");
        Files.createDirectories(dir);

        // 1. Crisp tactile sci-fi UI button click
        write(dir, "sfx_click", 0.055, t -> {
            double f = 980.0 + 440.0 * Math.min(1.0, t / 0.025);
            double tone = sine(f, t) * 0.7 + tri(f * 1.5, t) * 0.25;
            return tone * expEnv(t, 0.002, 58.0) * 0.72;
        });

        // 2. Soft sci-fi terminal / panel open chime (ascending 2-step)
        write(dir, "sfx_panel_open", 0.18, t -> {
            double n1 = (sine(440.0, t) + 0.3 * sine(880.0, t)) * expEnv(t, 0.004, 18.0);
            double t2 = Math.max(0.0, t - 0.055);
            double n2 = t >= 0.055
                ? (sine(659.25, t2) + 0.28 * sine(1318.5, t2)) * expEnv(t2, 0.004, 15.0)
                : 0.0;
            return (n1 * 0.45 + n2 * 0.55) * 0.65;
        });

        // 3. Soft sci-fi terminal / panel close chime (descending 2-step)
        write(dir, "sfx_panel_close", 0.15, t -> {
            double n1 = (sine(620.0, t) + 0.2 * sine(1240.0, t)) * expEnv(t, 0.003, 22.0);
            double t2 = Math.max(0.0, t - 0.045);
            double n2 = t >= 0.045
                ? (sine(415.0, t2) + 0.2 * sine(830.0, t2)) * expEnv(t2, 0.004, 18.0)
                : 0.0;
            return (n1 * 0.45 + n2 * 0.55) * 0.60;
        });

        // 4. EVA boot footstep on Martian sand/regolith (pure granular sand crunch, no metallic tone)
        writeBuffered(dir, "sfx_footstep", 0.16, (n) -> {
            double[] buf = new double[n];
            Random rng = new Random(4207);
            double lp1 = 0.0, lp2 = 0.0;
            double midLp = 0.0, midHp = 0.0;
            double gritLp = 0.0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) RATE;
                double raw = rng.nextDouble() * 2.0 - 1.0;

                // Soft muffled sand compression (2-pole low-pass noise, ~380 Hz)
                lp1 += 0.055 * (raw - lp1);
                lp2 += 0.055 * (lp1 - lp2);
                double sandWeight = lp2 * smoothEnv(t, 0.11, 0.014, 0.065) * 2.6;

                // Dry granular Martian sand/gravel crunch (band-passed noise ~1.2-3.2 kHz with grain texture)
                midLp += 0.36 * (raw - midLp);
                midHp += 0.12 * (midLp - midHp);
                double band = midLp - midHp;

                double gritRaw = rng.nextDouble();
                gritLp += 0.008 * (gritRaw - gritLp);
                double grainMod = 0.55 + 0.90 * gritLp;

                // Two-phase sole press + light toe scuff on sand
                double pressEnv = smoothEnv(t, 0.105, 0.012, 0.055);
                double scuffEnv = t >= 0.055 ? smoothEnv(t - 0.055, 0.105, 0.015, 0.055) * 0.55 : 0.0;
                double crunch = band * grainMod * (pressEnv + scuffEnv) * 1.15;

                buf[i] = sandWeight + crunch;
            }
            return buf;
        });

        // 5. WALL-E inspired miniature tracked Rover (tank tread clatter + DC gear-motor whir + brake)
        writeBuffered(dir, "sfx_rover_move", 0.19, (n) -> {
            double[] buf = new double[n];
            Random rng = new Random(7351);
            double motorPhase = 0.0;
            double treadPhase = 0.0;
            double tapAge = 1.0;
            double motorLp = 0.0;
            double noiseLp = 0.0, noiseHp = 0.0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) RATE;
                double progress = t / 0.19;
                // Smooth accel -> cruise -> brake velocity curve
                double vel = Math.sin(Math.PI * Math.pow(progress, 0.85));

                // Layer 1: Miniature DC gear-motor whine (pitches up on accel, down on brake)
                double motorHz = 250.0 + 310.0 * vel;
                motorPhase += 2.0 * Math.PI * motorHz / RATE;
                double pNorm = (motorPhase / (2.0 * Math.PI)) % 1.0;
                double triWave = 4.0 * Math.abs(pNorm - 0.5) - 1.0;
                double rawMotor = triWave * 0.58 + Math.sin(motorPhase * 2.0) * 0.28 + Math.sin(motorPhase * 3.0) * 0.14;
                motorLp += 0.18 * (rawMotor - motorLp);
                double motor = motorLp * vel * smoothEnv(t, 0.19, 0.012, 0.025) * 0.52;

                // Layer 2: Tracked tread-link clicks (rapid miniature tank-tread cadence)
                double clickRate = 16.0 + 32.0 * vel;
                treadPhase += clickRate / RATE;
                if (treadPhase >= 1.0) {
                    treadPhase -= 1.0;
                    tapAge = 0.0;
                }
                tapAge += 1.0 / RATE;
                double raw = rng.nextDouble() * 2.0 - 1.0;
                double treadClick = 0.0;
                if (tapAge < 0.018) {
                    double tapEnv = Math.exp(-tapAge * 260.0);
                    double mech = Math.sin(2.0 * Math.PI * 720.0 * tapAge) * 0.5
                        + Math.sin(2.0 * Math.PI * 1240.0 * tapAge) * 0.35
                        + raw * 0.35;
                    treadClick = mech * tapEnv * (0.45 + 0.55 * vel) * 0.68;
                }

                // Layer 3: Grounded rubber/grit roll texture
                noiseLp += 0.22 * (raw - noiseLp);
                noiseHp += 0.05 * (noiseLp - noiseHp);
                double grit = (noiseLp - noiseHp) * vel * 0.45;

                buf[i] = motor + treadClick + grit;
            }
            return buf;
        });

        // 6. Satisfying robotic crop harvest (scanner lock + bright double pluck)
        write(dir, "sfx_harvest", 0.26, t -> {
            double n1 = (sine(587.33, t) + 0.35 * sine(1174.66, t) + 0.15 * tri(1762.0, t))
                * expEnv(t, 0.004, 16.0);
            double t2 = Math.max(0.0, t - 0.075);
            double n2 = t >= 0.075
                ? (sine(880.0, t2) + 0.32 * sine(1760.0, t2) + 0.15 * sine(2640.0, t2)) * expEnv(t2, 0.004, 11.5)
                : 0.0;
            return (n1 * 0.46 + n2 * 0.60) * 0.68;
        });

        // 7. Hydroponic water spray + bright liquid droplets
        writeBuffered(dir, "sfx_water", 0.34, (n) -> {
            double[] buf = new double[n];
            Random rng = new Random(9001);
            double lp = 0.0;
            double prev = 0.0;
            double p1 = 0.0, p2 = 0.0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) RATE;
                double raw = rng.nextDouble() * 2.0 - 1.0;
                lp += 0.32 * (raw - lp);
                double spray = (lp - prev * 0.55) * smoothEnv(t, 0.26, 0.02, 0.12) * 0.42;
                prev = lp;

                double f1 = 420.0 + 440.0 * Math.min(1.0, t / 0.11);
                p1 += 2.0 * Math.PI * f1 / RATE;
                double drop1 = Math.sin(p1) * expEnv(t, 0.006, 17.0) * 0.48;

                double drop2 = 0.0;
                if (t >= 0.11) {
                    double t2 = t - 0.11;
                    double f2 = 540.0 + 480.0 * Math.min(1.0, t2 / 0.10);
                    p2 += 2.0 * Math.PI * f2 / RATE;
                    drop2 = Math.sin(p2) * expEnv(t2, 0.005, 16.0) * 0.42;
                }
                buf[i] = (spray + drop1 + drop2) * 0.78;
            }
            return buf;
        });

        // 8. Terminal > Run boot-up arpeggio (C5 -> E5 -> G5)
        double[] runNotes = {523.25, 659.25, 783.99};
        write(dir, "sfx_run", 0.24, t -> {
            double sum = 0.0;
            for (int i = 0; i < runNotes.length; i++) {
                double start = i * 0.055;
                if (t >= start) {
                    double lt = t - start;
                    double f = runNotes[i];
                    sum += (sine(f, lt) * 0.7 + tri(f * 2.0, lt) * 0.22) * expEnv(lt, 0.003, 14.0);
                }
            }
            return sum * 0.42;
        });

        // 9. Terminal Stop / Reset smooth power-down
        writeBuffered(dir, "sfx_stop", 0.19, (n) -> {
            double[] buf = new double[n];
            double phase = 0.0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) RATE;
                double f = 460.0 * Math.pow(0.48, t / 0.19);
                phase += 2.0 * Math.PI * f / RATE;
                double tone = Math.sin(phase) * 0.72 + Math.sin(phase * 2.0) * 0.18;
                buf[i] = tone * smoothEnv(t, 0.19, 0.008, 0.06) * 0.58;
            }
            return buf;
        });

        // 10. Astronaut emote bubble-pop upward chirp
        writeBuffered(dir, "sfx_emote", 0.14, (n) -> {
            double[] buf = new double[n];
            double phase = 0.0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) RATE;
                double f = 370.0 + 410.0 * Math.pow(Math.min(1.0, t / 0.10), 0.75);
                phase += 2.0 * Math.PI * f / RATE;
                double tone = Math.sin(phase) * 0.78 + Math.sin(phase * 2.0) * 0.22;
                buf[i] = tone * expEnv(t, 0.005, 19.0) * 0.65;
            }
            return buf;
        });

        // 11. Warm Mars restoration success fanfare (Cmaj9 bell arpeggio)
        double[] successNotes = {523.25, 659.25, 783.99, 987.77, 1046.50};
        write(dir, "sfx_success", 0.88, t -> {
            double sum = 0.0;
            for (int i = 0; i < successNotes.length; i++) {
                double start = i * 0.095;
                if (t >= start) {
                    double lt = t - start;
                    double f = successNotes[i];
                    double decay = (i == successNotes.length - 1) ? 3.2 : 5.5;
                    double note = sine(f, lt) * 0.68
                        + sine(f * 2.0, lt) * 0.22 * Math.exp(-4.0 * lt)
                        + sine(f * 3.0, lt) * 0.08 * Math.exp(-8.0 * lt);
                    sum += note * expEnv(lt, 0.006, decay);
                }
            }
            double fadeOut = t > 0.76 ? Math.max(0.0, (0.88 - t) / 0.12) : 1.0;
            return sum * 0.34 * fadeOut;
        });

        // 12. Clear, non-harsh sci-fi fail / warning two-step tone
        write(dir, "sfx_fail", 0.36, t -> {
            double n1 = (tri(311.13, t) * 0.65 + sine(155.56, t) * 0.35) * expEnv(t, 0.006, 9.5);
            double t2 = Math.max(0.0, t - 0.12);
            double n2 = t >= 0.12
                ? (tri(233.08, t2) * 0.65 + sine(116.54, t2) * 0.35) * expEnv(t2, 0.008, 7.2)
                : 0.0;
            double fadeOut = t > 0.30 ? Math.max(0.0, (0.36 - t) / 0.06) : 1.0;
            return (n1 * 0.45 + n2 * 0.58) * 0.62 * fadeOut;
        });
    }

    private static double sine(double hz, double t) {
        return Math.sin(2.0 * Math.PI * hz * t);
    }

    private static double tri(double hz, double t) {
        double phase = (hz * t) % 1.0;
        if (phase < 0.0) phase += 1.0;
        return 4.0 * Math.abs(phase - 0.5) - 1.0;
    }

    private static double expEnv(double t, double attack, double decayRate) {
        double a = attack <= 0.0 ? 1.0 : Math.min(1.0, t / attack);
        return a * Math.exp(-decayRate * t);
    }

    private static double smoothEnv(double t, double len, double attack, double release) {
        double a = attack <= 0.0 ? 1.0 : Math.min(1.0, t / attack);
        double r = release <= 0.0 ? 1.0 : Math.min(1.0, Math.max(0.0, (len - t) / release));
        return a * r;
    }

    private static void write(Path dir, String name, double seconds, DoubleUnaryOperator f) throws IOException {
        int n = (int) (seconds * RATE);
        double[] buf = new double[n];
        for (int i = 0; i < n; i++) {
            buf[i] = f.applyAsDouble(i / (double) RATE);
        }
        writeSamples(dir, name, buf);
    }

    @FunctionalInterface
    private interface BufferGenerator {
        double[] generate(int sampleCount);
    }

    private static void writeBuffered(Path dir, String name, double seconds, BufferGenerator gen) throws IOException {
        int n = (int) (seconds * RATE);
        writeSamples(dir, name, gen.generate(n));
    }

    private static void writeSamples(Path dir, String name, double[] samples) throws IOException {
        int n = samples.length;
        // Short 3ms fade-out safety to avoid end clicks
        int tail = Math.min(n, (int) (0.003 * RATE));
        for (int i = 0; i < tail; i++) {
            samples[n - 1 - i] *= (i / (double) tail);
        }
        // Peak-normalize to ~-0.7 dBFS so every clip has strong, consistent loudness without clipping
        double peak = 0.0;
        for (int i = 0; i < n; i++) {
            peak = Math.max(peak, Math.abs(samples[i]));
        }
        double norm = peak > 1e-6 ? (0.92 / peak) : 1.0;
        ByteBuffer data = ByteBuffer.allocate(n * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < n; i++) {
            double v = Math.max(-1.0, Math.min(1.0, samples[i] * norm));
            data.putShort((short) Math.round(v * Short.MAX_VALUE));
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteBuffer h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
        h.put("RIFF".getBytes()).putInt(36 + n * 2).put("WAVE".getBytes());
        h.put("fmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
            .putInt(RATE).putInt(RATE * 2).putShort((short) 2).putShort((short) 16);
        h.put("data".getBytes()).putInt(n * 2);
        out.write(h.array());
        out.write(data.array());
        Files.write(dir.resolve(name + ".wav"), out.toByteArray());
    }
}
