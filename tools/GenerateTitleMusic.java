import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Generates the project-owned title screen music: a quiet Mars ambient loop (soft pad, slow
 * arpeggio, low bass, faint wind) as 16-bit mono 22.05 kHz WAV. No third-party audio; output is
 * repeatable. Every note's tail wraps to the start, so the 32-second file loops without a seam.
 * Run: java tools/GenerateTitleMusic.java assets/audio/title
 */
public final class GenerateTitleMusic {
    private static final int RATE = 22050;
    private static final double BAR = 4.0;
    private static final int[][] CHORDS = {
        {45, 57, 60, 64, 71}, // Am(add9)
        {41, 53, 57, 60, 64}, // Fmaj7
        {48, 55, 59, 64, 67}, // Cmaj7
        {43, 55, 59, 62, 66}, // G(maj7)
        {45, 57, 60, 64, 67}, // Am7
        {50, 57, 60, 65, 69}, // Dm7
        {41, 57, 60, 64, 67}, // Fmaj9
        {40, 57, 59, 64, 68}, // E(sus) -> back to Am
    };
    /** Arpeggio pattern: indexes into the chord's upper notes, one per eighth note. */
    private static final int[] ARP = {1, 2, 3, 4, 3, 2, 3, 4};

    private GenerateTitleMusic() {}

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "assets/audio/title");
        Files.createDirectories(dir);
        double[] out = new double[(int) (RATE * BAR * CHORDS.length)];
        double step = BAR / 8.0;
        for (int c = 0; c < CHORDS.length; c++) {
            int[] chord = CHORDS[c];
            double start = c * BAR;
            addBass(out, start, BAR * 1.1, hz(chord[0]), 0.16);
            for (int n = 1; n < chord.length; n++) addPad(out, start, BAR + 1.6, hz(chord[n]), 0.045);
            for (int s = 0; s < 8; s++) {
                if (c % 2 == 1 && s == 7) continue; // breathe every other bar
                double t = start + s * step;
                double f = hz(chord[ARP[s]] + 12);
                addPluck(out, t, 1.4, f, s == 0 ? 0.11 : 0.075);
                addPluck(out, t + 0.75, 1.2, f, 0.022); // soft echo
            }
        }
        addWind(out, 0.018);
        write(dir.resolve("music_title.wav"), out, 0.8);
    }

    private static double hz(int midi) {
        return 440.0 * Math.pow(2.0, (midi - 69) / 12.0);
    }

    private static void addPad(double[] out, double start, double length, double f, double amp) {
        int n = (int) (length * RATE);
        int at = (int) (start * RATE);
        for (int i = 0; i < n; i++) {
            double t = i / (double) RATE;
            double env = Math.min(1.0, t / 1.4) * Math.min(1.0, (length - t) / 1.6);
            double v = Math.sin(2 * Math.PI * f * 1.003 * t) + Math.sin(2 * Math.PI * f * 0.997 * t)
                + 0.25 * Math.sin(2 * Math.PI * f * 2.0 * t + 0.6 * Math.sin(2 * Math.PI * 0.2 * t));
            out[(at + i) % out.length] += v * env * amp;
        }
    }

    private static void addPluck(double[] out, double start, double length, double f, double amp) {
        int n = (int) (length * RATE);
        int at = (int) (start * RATE);
        for (int i = 0; i < n; i++) {
            double t = i / (double) RATE;
            double env = Math.min(1.0, t / 0.006) * Math.exp(-t * 3.2);
            double x = 2 * Math.PI * f * t;
            double v = Math.sin(x) + 0.28 * Math.sin(3 * x) * Math.exp(-t * 6) + 0.12 * Math.sin(2 * x);
            out[(at + i) % out.length] += v * env * amp;
        }
    }

    private static void addBass(double[] out, double start, double length, double f, double amp) {
        int n = (int) (length * RATE);
        int at = (int) (start * RATE);
        for (int i = 0; i < n; i++) {
            double t = i / (double) RATE;
            double env = Math.min(1.0, t / 0.08) * Math.min(1.0, (length - t) / 0.5) * (0.7 + 0.3 * Math.exp(-t));
            double x = 2 * Math.PI * f * t;
            out[(at + i) % out.length] += (Math.sin(x) + 0.2 * Math.sin(2 * x)) * env * amp;
        }
    }

    /** Low, slowly swelling noise; the swell period divides the loop so it joins cleanly. */
    private static void addWind(double[] out, double amp) {
        Random rnd = new Random(11L);
        double lp = 0.0;
        double loop = out.length / (double) RATE;
        for (int i = 0; i < out.length; i++) {
            lp += (rnd.nextDouble() * 2 - 1 - lp) * 0.02;
            double t = i / (double) RATE;
            double swell = 0.6 + 0.4 * Math.sin(2 * Math.PI * t * 2 / loop);
            out[i] += lp * swell * amp * 6;
        }
    }

    private static void write(Path file, double[] samples, double peakTarget) throws IOException {
        double peak = 1e-9;
        for (double s : samples) peak = Math.max(peak, Math.abs(s));
        double gain = peakTarget / peak;
        ByteBuffer buf = ByteBuffer.allocate(44 + samples.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        buf.put("RIFF".getBytes()).putInt(36 + samples.length * 2).put("WAVE".getBytes());
        buf.put("fmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
            .putInt(RATE).putInt(RATE * 2).putShort((short) 2).putShort((short) 16);
        buf.put("data".getBytes()).putInt(samples.length * 2);
        for (double s : samples) buf.putShort((short) Math.round(Math.max(-1, Math.min(1, s * gain)) * 32767));
        Files.write(file, buf.array());
    }
}
