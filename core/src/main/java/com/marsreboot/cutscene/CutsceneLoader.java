package com.marsreboot.cutscene;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/** Reads and validates a cutscene script. Problems are reported as {@link IllegalArgumentException}. */
public final class CutsceneLoader {
    private CutsceneLoader() {}

    /** @param fileExists tests a path relative to the assets folder */
    public static CutsceneScript parse(String json, Predicate<String> fileExists) {
        JsonValue root = new JsonReader().parse(json);
        Map<String, CutsceneScript.Sprite> sprites = new LinkedHashMap<>();
        for (JsonValue v : root.get("sprites")) {
            int cols = v.getInt("cols", 1);
            int rows = v.getInt("rows", 1);
            require(cols > 0 && rows > 0, "sprite '" + v.name + "' needs positive cols and rows");
            sprites.put(v.name, new CutsceneScript.Sprite(file(v.getString("file"), fileExists), cols, rows,
                v.getBoolean("additive", false)));
        }
        Map<String, String> music = files(root.get("music"), fileExists);
        Map<String, String> sounds = files(root.get("sounds"), fileExists);

        List<CutsceneScript.Shot> shots = new ArrayList<>();
        for (JsonValue v : root.get("shots")) {
            String id = v.getString("id");
            float duration = v.getFloat("duration");
            require(duration > 0f, "shot '" + id + "' needs a duration above 0");
            List<CutsceneCue> cues = new ArrayList<>();
            for (JsonValue c : v.get("cues")) {
                try {
                    cues.add(cue(c, duration, sprites, music, sounds));
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException("shot '" + id + "': " + e.getMessage(), e);
                }
            }
            shots.add(new CutsceneScript.Shot(id, duration, List.copyOf(cues)));
        }
        require(!shots.isEmpty(), "script has no shots");
        return new CutsceneScript(sprites, music, sounds, shots);
    }

    private static CutsceneCue cue(JsonValue c, float shotDuration, Map<String, CutsceneScript.Sprite> sprites,
                                   Map<String, String> music, Map<String, String> sounds) {
        String type = c.getString("type");
        float at = c.getFloat("at", 0f);
        float end = c.has("for") ? at + c.getFloat("for") : shotDuration;
        require(at >= 0f && at < shotDuration, type + " cue 'at' " + at + " is outside the shot");
        require(end > at && end <= shotDuration + 0.001f, type + " cue ends outside the shot: " + end);
        return switch (type) {
            case "camera" -> camera(c, at, end);
            case "sprite" -> sprite(c, at, end, sprites);
            case "portrait" -> {
                String id = known(c.getString("sprite"), sprites, "sprite");
                int expression = c.getInt("expression");
                requireFrame(expression, sprites.get(id), id);
                yield new PortraitCue(at, end, id, expression);
            }
            case "subtitle" -> {
                float cps = c.getFloat("cps", 28f);
                require(cps > 0f, "subtitle cps must be above 0");
                yield new SubtitleCue(at, end, c.getString("speaker", ""), c.getString("text"), cps);
            }
            case "text" -> new TextCue(at, end, choice(TextCue.Style.class, c.getString("style")),
                c.getString("text"), c.getFloat("cps", 0f), c.getFloat("y", 0f));
            case "music" -> {
                String id = c.getString("music");
                yield new AudioCue(at, true, id.equals("none") ? id : known(id, music, "music"));
            }
            case "sound" -> new AudioCue(at, false, known(c.getString("sound"), sounds, "sound"));
            case "shake", "flash", "fade", "dust", "exhaust" -> {
                float from = c.getFloat("from");
                float x = c.getFloat("x", 0f);
                float y = c.getFloat("y", 0f);
                yield new EffectCue(at, end, choice(EffectCue.Kind.class, type), from, c.getFloat("to", from),
                    x, y, c.getFloat("toX", x), c.getFloat("toY", y), depth(c), ease(c));
            }
            default -> throw new IllegalArgumentException("unknown cue type '" + type + "'");
        };
    }

    private static CameraCue camera(JsonValue c, float at, float end) {
        float x = c.getFloat("fromX", 0f);
        float y = c.getFloat("fromY", 0f);
        float z = c.getFloat("fromZ", 0f);
        return new CameraCue(at, end, x, y, z,
            c.getFloat("toX", x), c.getFloat("toY", y), c.getFloat("toZ", z), ease(c));
    }

    private static SpriteCue sprite(JsonValue c, float at, float end, Map<String, CutsceneScript.Sprite> sprites) {
        String id = known(c.getString("sprite"), sprites, "sprite");
        int[] frames = c.has("frames") ? c.get("frames").asIntArray() : new int[] {0};
        require(frames.length > 0, "sprite '" + id + "' has no frames");
        for (int frame : frames) requireFrame(frame, sprites.get(id), id);
        float width = c.getFloat("width");
        float height = c.getFloat("height");
        require(width > 0f && height > 0f, "sprite '" + id + "' needs a positive size");
        float x = c.getFloat("x", 0f);
        float y = c.getFloat("y", 0f);
        float scale = c.getFloat("scale", 1f);
        float rotation = c.getFloat("rotation", 0f);
        float alpha = c.getFloat("alpha", 1f);
        return new SpriteCue(at, end, id, x, y, c.getFloat("toX", x), c.getFloat("toY", y), width, height, depth(c),
            scale, c.getFloat("toScale", scale), rotation, c.getFloat("toRotation", rotation),
            alpha, c.getFloat("toAlpha", alpha), frames, c.getFloat("fps", 0f), c.getBoolean("loop", true),
            c.getBoolean("flipX", false), Color.rgba8888(Color.valueOf(c.getString("tint", "FFFFFF"))),
            c.getFloat("bob", 0f), ease(c));
    }

    private static Interpolation ease(JsonValue c) {
        String name = c.getString("ease", "smooth");
        return switch (name) {
            case "linear" -> Interpolation.linear;
            case "smooth" -> Interpolation.smooth;
            case "in" -> Interpolation.pow3In;
            case "out" -> Interpolation.pow3Out;
            default -> throw new IllegalArgumentException("unknown ease '" + name + "'");
        };
    }

    private static float depth(JsonValue c) {
        float depth = c.getFloat("depth", 1f);
        require(depth >= 0.4f && depth <= 10f, "depth must be between 0.4 and 10, was " + depth);
        return depth;
    }

    private static <E extends Enum<E>> E choice(Class<E> type, String name) {
        try {
            return Enum.valueOf(type, name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown " + type.getSimpleName() + " '" + name + "'", e);
        }
    }

    private static Map<String, String> files(JsonValue values, Predicate<String> fileExists) {
        Map<String, String> result = new LinkedHashMap<>();
        for (JsonValue v : values) result.put(v.name, file(v.asString(), fileExists));
        return result;
    }

    private static String file(String path, Predicate<String> fileExists) {
        require(fileExists.test(path), "missing file: " + path);
        return path;
    }

    private static String known(String id, Map<String, ?> ids, String kind) {
        require(ids.containsKey(id), "unknown " + kind + " '" + id + "'");
        return id;
    }

    private static void requireFrame(int frame, CutsceneScript.Sprite sprite, String id) {
        require(frame >= 0 && frame < sprite.cols() * sprite.rows(), "sprite '" + id + "' has no frame " + frame);
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException(message);
    }
}
