import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Turns generated cutscene images into game sprites: removes the magenta background, samples the
 * dominant colour of every art pixel (no blending), merges near-identical colours and crops cutouts.
 * Run: java tools/BakeCutsceneAssets.java build/cutscene-gen/out assets/cutscene
 */
public final class BakeCutsceneAssets {
    /** {@code width} and {@code height} are the output grid before cropping. */
    private record Job(String source, String target, int width, int height, boolean cutout, boolean crop, boolean cropRows) {
        Job(String source, String target, int width, int height, boolean cutout, boolean crop) {
            this(source, target, width, height, cutout, crop, false);
        }
    }

    private static final int MAX_COLORS = 48;
    private static final int MERGE_DISTANCE = 18;

    private static final List<Job> JOBS = List.of(
        new Job("B_sky", "sky", 1376, 768, false, false),
        new Job("B_mountains", "mountains", 688, 384, true, true),
        new Job("B_dunes", "dunes", 688, 384, true, true),
        new Job("B_rocks", "rocks", 688, 384, true, true),
        new Job("B_storm", "storm", 688, 384, true, true),
        new Job("C_rocket", "rocket", 128, 190, true, true),
        new Job("C_pad", "pad", 224, 300, true, true),
        new Job("D_portraits", "portraits", 344, 192, true, false),
        new Job("D_portraits_talk", "portraits_talk", 344, 192, true, false),
        new Job("D_portraits_blink", "portraits_blink", 344, 192, true, false),
        new Job("E_screen", "screen", 344, 192, false, false),
        // Ending (docs/mars/ending/raw): the crew strip keeps its four equal cells, so only rows are cropped.
        new Job("F_sky_dawn", "sky_dawn", 1376, 768, false, false),
        new Job("F_crew", "crew", 344, 192, true, false, true),
        new Job("F_ramp", "ramp", 256, 256, true, true));

    public static void main(String[] args) throws IOException {
        Path in = Path.of(args[0]);
        Path out = Path.of(args[1]);
        Files.createDirectories(out);
        for (Job job : JOBS) {
            Path source = in.resolve(job.source() + ".png");
            if (!Files.exists(source)) {
                System.out.println("MISSING " + source);
                continue;
            }
            BufferedImage image = ImageIO.read(source.toFile());
            BufferedImage baked = sample(image, job);
            int colors = limitColors(baked);
            if (job.crop()) baked = crop(baked);
            else if (job.cropRows()) baked = cropRows(baked);
            ImageIO.write(baked, "png", out.resolve(job.target() + ".png").toFile());
            System.out.printf("%s %dx%d -> %s.png %dx%d, %d colours%n", job.source(), image.getWidth(),
                image.getHeight(), job.target(), baked.getWidth(), baked.getHeight(), colors);
        }
    }

    private static BufferedImage sample(BufferedImage image, Job job) {
        BufferedImage result = new BufferedImage(job.width(), job.height(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < job.height(); y++) {
            for (int x = 0; x < job.width(); x++) {
                int x0 = x * image.getWidth() / job.width();
                int x1 = Math.max(x0 + 1, (x + 1) * image.getWidth() / job.width());
                int y0 = y * image.getHeight() / job.height();
                int y1 = Math.max(y0 + 1, (y + 1) * image.getHeight() / job.height());
                result.setRGB(x, y, dominant(image, x0, y0, x1, y1, job.cutout()));
            }
        }
        return result;
    }

    /** Average of the most common colour group in the cell, or transparent when mostly background. */
    private static int dominant(BufferedImage image, int x0, int y0, int x1, int y1, boolean cutout) {
        Map<Integer, int[]> groups = new HashMap<>();
        int background = 0;
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int rgb = image.getRGB(x, y);
                int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
                if (cutout && Math.min(r, b) - g > 45) { // magenta, including blended edge pixels
                    background++;
                    continue;
                }
                int[] group = groups.computeIfAbsent((r >> 4) << 8 | (g >> 4) << 4 | b >> 4, k -> new int[4]);
                group[0]++;
                group[1] += r;
                group[2] += g;
                group[3] += b;
            }
        }
        if (groups.isEmpty() || background * 2 > (x1 - x0) * (y1 - y0)) return 0;
        int[] best = null;
        for (int[] group : groups.values()) if (best == null || group[0] > best[0]) best = group;
        return 0xFF000000 | best[1] / best[0] << 16 | best[2] / best[0] << 8 | best[3] / best[0];
    }

    /** Replaces each colour with the most common similar one; past the limit, with the nearest kept one. */
    private static int limitColors(BufferedImage image) {
        Map<Integer, Integer> counts = new HashMap<>();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int color = image.getRGB(x, y);
                if (color != 0) counts.merge(color, 1, Integer::sum);
            }
        }
        List<Integer> byCount = new ArrayList<>(counts.keySet());
        byCount.sort((a, b) -> counts.get(b).equals(counts.get(a)) ? Integer.compare(a, b) : counts.get(b) - counts.get(a));
        List<Integer> palette = new ArrayList<>();
        Map<Integer, Integer> mapped = new HashMap<>();
        for (int color : byCount) {
            int nearest = 0;
            double best = Double.MAX_VALUE;
            for (int kept : palette) {
                double distance = distance(color, kept);
                if (distance < best) {
                    best = distance;
                    nearest = kept;
                }
            }
            if (palette.size() < MAX_COLORS && best > MERGE_DISTANCE) {
                palette.add(color);
                nearest = color;
            }
            mapped.put(color, nearest);
        }
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int color = image.getRGB(x, y);
                if (color != 0) image.setRGB(x, y, mapped.get(color));
            }
        }
        return palette.size();
    }

    private static double distance(int a, int b) {
        int r = (a >> 16 & 255) - (b >> 16 & 255);
        int g = (a >> 8 & 255) - (b >> 8 & 255);
        int bl = (a & 255) - (b & 255);
        return Math.sqrt(r * r + g * g + bl * bl);
    }

    /** Crops empty rows above and below only, so a sprite sheet keeps its column layout. */
    private static BufferedImage cropRows(BufferedImage image) {
        int minY = image.getHeight(), maxY = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) == 0) continue;
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }
        if (maxY < 0) throw new IllegalStateException("image is completely transparent");
        return image.getSubimage(0, minY, image.getWidth(), maxY - minY + 1);
    }

    private static BufferedImage crop(BufferedImage image) {
        int minX = image.getWidth(), minY = image.getHeight(), maxX = -1, maxY = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) == 0) continue;
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }
        if (maxX < 0) throw new IllegalStateException("image is completely transparent");
        return image.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }
}
