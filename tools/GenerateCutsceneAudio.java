import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Generates the project-owned intro cutscene music and sounds as 16-bit mono 22.05 kHz WAV
 * (no third-party audio). Output is repeatable.
 * Run: java tools/GenerateCutsceneAudio.java assets/audio/cutscene
 */
public final class GenerateCutsceneAudio {
    private static final int RATE = 22050;
    private static final int REST = 0;

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "assets/audio/cutscene");
        Files.createDirectories(dir);

        // Music: MIDI notes, one chord per bar and eight melody steps per bar. Every loop is 16 seconds.
        music(dir, "music_calm", new int[][] {{45, 52, 57, 60}, {41, 48, 53, 57}, {48, 55, 60, 64}, {43, 50, 55, 59}},
            new int[] {69, REST, 72, REST, 76, REST, 72, REST, 69, REST, 72, REST, 77, REST, 76, REST,
                67, REST, 72, REST, 76, REST, 79, REST, 74, REST, 71, REST, 67, REST, REST, REST}, 0.16, false);
        music(dir, "music_sad", new int[][] {{45, 52, 57, 60}, {40, 47, 52, 55}, {41, 48, 53, 57}, {40, 47, 52, 56}},
            new int[] {76, REST, REST, REST, 72, REST, 71, REST, 67, REST, REST, REST, 71, REST, REST, REST,
                69, REST, REST, REST, 72, REST, 69, REST, 68, REST, REST, REST, REST, REST, REST, REST}, 0.17, false);
        music(dir, "music_hope", new int[][] {{41, 48, 53, 57}, {43, 50, 55, 59}, {45, 52, 57, 60}, {48, 55, 60, 64}},
            new int[] {69, 72, 77, 72, 81, 77, 72, 77, 71, 74, 79, 74, 83, 79, 74, 79,
                72, 76, 81, 76, 84, 81, 76, 81, 76, 79, 84, 79, 88, 84, 79, 76}, 0.14, true);

        write(dir, "sfx_wind", wind(4.0, 0.04, 0.5), 0.45);
        write(dir, "sfx_storm", wind(7.0, 0.11, 0.9), 0.85);
        write(dir, "sfx_rocket", rocket(6.5), 0.9);
        write(dir, "sfx_impact", impact(1.2), 0.9);
        write(dir, "sfx_static", radioStatic(1.6), 0.5);
        write(dir, "sfx_alarm", alarm(1.8), 0.45);
        write(dir, "sfx_boot", boot(1.3), 0.55);
        write(dir, "sfx_type", typing(1.5), 0.5);
        write(dir, "sfx_blip", blip(0.045), 0.6);
    }

    private static void music(Path dir, String name, int[][] chords, int[] melody, double level, boolean driving)
            throws IOException {
        double bar = 4.0;
        double step = bar / 8.0;
        double[] out = new double[(int) (RATE * bar * chords.length)];
        for (int c = 0; c < chords.length; c++) {
            for (int n = 0; n < chords[c].length; n++) {
                addNote(out, c * bar, bar * 1.25, hz(chords[c][n]), n == 0 ? 0.22 : 0.11, 0.7, false);
            }
            if (driving) {
                for (int beat = 0; beat < 8; beat++) addNote(out, c * bar + beat * step, 0.3, hz(chords[c][0]), 0.15, 0.005, true);
            }
        }
        for (int i = 0; i < melody.length; i++) {
            if (melody[i] == REST) continue;
            addNote(out, i * step, 1.6, hz(melody[i]), level, 0.01, true);
            addNote(out, i * step + 0.375, 1.2, hz(melody[i]), level * 0.3, 0.01, true); // soft echo
        }
        write(dir, name, out, 0.8);
    }

    /** Adds a note; tails wrap to the start so the track loops without a gap. */
    private static void addNote(double[] out, double start, double length, double hz, double level,
                                double attack, boolean plucked) {
        int begin = (int) (start * RATE);
        int count = (int) (length * RATE);
        for (int i = 0; i < count; i++) {
            double t = i / (double) RATE;
            double tail = Math.min(1.0, (length - t) / Math.min(0.8, length * 0.4));
            double envelope = Math.min(1.0, t / attack) * tail * (plucked ? Math.exp(-2.6 * t) : 1.0);
            double phase = 2 * Math.PI * hz * t;
            double tone = plucked
                ? Math.sin(phase) + 0.35 * Math.sin(2 * phase) * Math.exp(-5 * t) + 0.12 * Math.sin(3 * phase)
                : Math.sin(phase) + 0.5 * Math.sin(phase * 1.004) + 0.2 * Math.sin(2 * phase);
            out[(begin + i) % out.length] += tone * envelope * level;
        }
    }

    private static double[] wind(double seconds, double brightness, double gust) {
        Random random = new Random(71);
        double[] out = new double[(int) (seconds * RATE)];
        double a = 0, b = 0;
        for (int i = 0; i < out.length; i++) {
            double t = i / (double) RATE;
            double swell = 1 - gust * 0.5 * (1 + Math.sin(2.1 * t) * Math.sin(0.83 * t + 1));
            double cutoff = brightness * (0.6 + 0.6 * (0.5 + 0.5 * Math.sin(1.3 * t)));
            a += cutoff * (random.nextDouble() * 2 - 1 - a);
            b += cutoff * (a - b);
            out[i] = b * (0.35 + swell) * edges(t, seconds, 0.6, 1.2);
        }
        return out;
    }

    private static double[] rocket(double seconds) {
        Random random = new Random(19);
        double[] out = new double[(int) (seconds * RATE)];
        double low = 0, mid = 0;
        for (int i = 0; i < out.length; i++) {
            double t = i / (double) RATE;
            double noise = random.nextDouble() * 2 - 1;
            low += 0.03 * (noise - low);
            mid += 0.16 * (noise - mid);
            double fade = 1 - 0.75 * t / seconds; // flying away
            out[i] = (low * 3 + mid * 0.5 * fade + 0.2 * Math.sin(2 * Math.PI * 43 * t)) * fade * edges(t, seconds, 0.5, 1.8);
        }
        return out;
    }

    private static double[] impact(double seconds) {
        Random random = new Random(5);
        double[] out = new double[(int) (seconds * RATE)];
        double low = 0, phase = 0;
        for (int i = 0; i < out.length; i++) {
            double t = i / (double) RATE;
            low += 0.2 * (random.nextDouble() * 2 - 1 - low);
            phase += 2 * Math.PI * (38 + 90 * Math.exp(-14 * t)) / RATE;
            out[i] = (Math.sin(phase) * Math.exp(-5 * t) + low * 1.3 * Math.exp(-11 * t)) * edges(t, seconds, 0.002, 0.2);
        }
        return out;
    }

    private static double[] radioStatic(double seconds) {
        Random random = new Random(33);
        double[] out = new double[(int) (seconds * RATE)];
        double previous = 0, gate = 1;
        for (int i = 0; i < out.length; i++) {
            double t = i / (double) RATE;
            if (i % (RATE / 28) == 0) gate = random.nextDouble() < 0.3 ? 0.15 : 1;
            double noise = random.nextDouble() * 2 - 1;
            out[i] = ((noise - previous) * 0.5 * gate + 0.1 * Math.sin(2 * Math.PI * 1150 * t) * (1 - gate))
                * edges(t, seconds, 0.01, 0.05);
            previous = noise;
        }
        return out;
    }

    private static double[] alarm(double seconds) {
        double[] out = new double[(int) (seconds * RATE)];
        for (int i = 0; i < out.length; i++) {
            double t = i / (double) RATE;
            double beat = t % 0.6;
            double hz = beat < 0.3 ? 659 : 494;
            out[i] = Math.tanh(2 * Math.sin(2 * Math.PI * hz * t)) * edges(beat % 0.3, 0.3, 0.01, 0.08);
        }
        return out;
    }

    private static double[] boot(double seconds) {
        double[] out = new double[(int) (seconds * RATE)];
        int[] notes = {60, 67, 72, 79};
        for (int n = 0; n < notes.length; n++) {
            int begin = (int) (n * 0.16 * RATE);
            for (int i = begin; i < out.length; i++) {
                double t = (i - begin) / (double) RATE;
                out[i] += (Math.sin(2 * Math.PI * hz(notes[n]) * t) + 0.3 * Math.sin(4 * Math.PI * hz(notes[n]) * t))
                    * Math.min(1, t / 0.005) * Math.exp(-7 * t);
            }
        }
        return out;
    }

    private static double[] typing(double seconds) {
        Random random = new Random(88);
        double[] out = new double[(int) (seconds * RATE)];
        for (double at = 0.02; at < seconds - 0.08; at += 0.07 + random.nextDouble() * 0.07) {
            int begin = (int) (at * RATE);
            double hz = 1500 + random.nextDouble() * 700;
            for (int i = 0; i < RATE / 25; i++) {
                double t = i / (double) RATE;
                out[begin + i] += (0.6 * (random.nextDouble() * 2 - 1) + 0.4 * Math.sin(2 * Math.PI * hz * t)) * Math.exp(-150 * t);
            }
        }
        return out;
    }

    private static double[] blip(double seconds) {
        double[] out = new double[(int) (seconds * RATE)];
        for (int i = 0; i < out.length; i++) {
            double t = i / (double) RATE;
            out[i] = Math.tanh(1.5 * Math.sin(2 * Math.PI * 520 * t)) * edges(t, seconds, 0.003, 0.03);
        }
        return out;
    }

    private static double edges(double t, double length, double in, double out) {
        return Math.max(0, Math.min(1, Math.min(t / in, (length - t) / out)));
    }

    private static double hz(int midi) {
        return 440.0 * Math.pow(2, (midi - 69) / 12.0);
    }

    /** Writes the samples with their loudest point at {@code peak}. */
    private static void write(Path dir, String name, double[] samples, double peak) throws IOException {
        double loudest = 1e-9;
        for (double s : samples) loudest = Math.max(loudest, Math.abs(s));
        int bytes = samples.length * 2;
        ByteBuffer wav = ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes()).putInt(36 + bytes).put("WAVEfmt ".getBytes()).putInt(16);
        wav.putShort((short) 1).putShort((short) 1).putInt(RATE).putInt(RATE * 2);
        wav.putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(bytes);
        for (double s : samples) wav.putShort((short) Math.round(s / loudest * peak * 32767));
        Files.write(dir.resolve(name + ".wav"), wav.array());
        System.out.printf("%s.wav %.1fs %d KB%n", name, samples.length / (double) RATE, (44 + bytes) / 1024);
    }
}
