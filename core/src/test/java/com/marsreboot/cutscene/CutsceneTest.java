package com.marsreboot.cutscene;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dependency-free checks of the cutscene timeline, loader and the shipped script (no OpenGL). */
public final class CutsceneTest {
    private static int count;

    private static final class Recorder implements CutsceneAudioOutput {
        final List<String> events = new ArrayList<>();
        int blips;
        @Override public void music(String id) { events.add("music:" + id); }
        @Override public void sound(String id) { events.add("sound:" + id); }
        @Override public void blip() { blips++; }
        @Override public void stopSounds() { events.add("stop"); }
    }

    private static final String SAMPLE = """
        {"sprites":{"hero":{"file":"hero.png","cols":4,"rows":4}},
         "music":{"calm":"calm.wav"},"sounds":{"hit":"hit.wav"},
         "shots":[
          {"id":"one","duration":4,"cues":[
            {"type":"camera","fromX":0,"toX":100,"ease":"linear"},
            {"type":"sprite","sprite":"hero","x":10,"y":20,"toX":50,"depth":2,"width":48,"height":56,"frames":[0,1],"fps":2},
            {"type":"sound","at":1,"sound":"hit"},
            {"type":"subtitle","at":1,"text":"Halo Mars","cps":3},
            {"type":"shake","at":0,"from":1,"to":1}]},
          {"id":"two","duration":2,"cues":[
            {"type":"music","at":0.5,"music":"calm"},
            {"type":"sound","at":0.5,"sound":"hit"},
            {"type":"fade","from":0,"to":1}]},
          {"id":"three","duration":1,"cues":[]}]}
        """;

    public static void main(String[] args) throws Exception {
        frameRateIndependence();
        advanceAndSkip();
        sampling();
        loaderRejectsBadScripts();
        shippedScript(Path.of(args.length > 0 ? args[0] : "assets"));
        System.out.println("PASS: " + count + " cutscene timeline, loader and script assertions.");
    }

    private static CutsceneTimeline timeline(Recorder audio, int[] finished) {
        return new CutsceneTimeline(CutsceneLoader.parse(SAMPLE, path -> true), audio, () -> finished[0]++);
    }

    private static void frameRateIndependence() {
        List<String> expected = List.of("sound:hit", "music:calm", "sound:hit");
        for (float fps : new float[] {30f, 60f, 144f, 0.1f}) {
            Recorder audio = new Recorder();
            int[] finished = new int[1];
            CutsceneTimeline t = timeline(audio, finished);
            for (int i = 0; i < Math.ceil(8f * fps) + 1; i++) t.update(1f / fps);
            check(audio.events.equals(expected), "one-shot cues fire once, in order, at " + fps + " fps: " + audio.events);
            check(finished[0] == 1 && t.isFinished(), "finishes exactly once at " + fps + " fps");
        }
        CutsceneTimeline a = timeline(new Recorder(), new int[1]);
        CutsceneTimeline b = timeline(new Recorder(), new int[1]);
        for (int i = 0; i < 60; i++) a.update(1f / 30f);
        b.update(2f);
        near(a.sample(false).cameraX, b.sample(false).cameraX, "camera depends on time, not on step count");
        near(b.sample(false).cameraX, 50f, "camera is half way after half the shot");
    }

    private static void advanceAndSkip() {
        Recorder audio = new Recorder();
        int[] finished = new int[1];
        CutsceneTimeline t = timeline(audio, finished);
        for (int i = 0; i < 24; i++) t.update(0.1f);
        check(audio.blips == 1, "one blip per three typed characters, was " + audio.blips);
        check(t.sample(false).subtitle.visibleChars() < 9, "subtitle is still typing");
        t.advance();
        check(t.shotIndex() == 0 && t.sample(false).subtitle.visibleChars() == 9, "first press completes the text");
        t.update(0.1f);
        check(t.sample(false).subtitle.visibleChars() == 9, "completed text stays complete");
        t.advance();
        check(t.shotIndex() == 1, "second press moves to the next shot");
        t.advance();
        check(t.shotIndex() == 2, "a shot without text advances at once");
        check(audio.events.contains("music:calm"), "music from a skipped shot still starts");
        check(audio.events.stream().filter("sound:hit"::equals).count() == 1, "sounds from a skipped shot stay silent");
        t.advance();
        t.advance();
        t.skipAll();
        t.update(5f);
        check(finished[0] == 1, "advancing past the end, skipping and updating finish only once");

        int[] skipped = new int[1];
        CutsceneTimeline s = timeline(new Recorder(), skipped);
        s.skipAll();
        s.skipAll();
        check(skipped[0] == 1 && s.isFinished(), "skip finishes once");
    }

    private static void sampling() {
        CutsceneTimeline t = timeline(new Recorder(), new int[1]);
        t.update(2f);
        CutsceneFrame f = t.sample(false);
        check(f.sprites.size() == 1, "sprite is visible");
        near(f.sprites.get(0).x, 30f, "sprite is half way along its path");
        check(f.sprites.get(0).frame == 0, "sprite animation loops by time");
        check(f.shake == 1f, "shake is active");
        CutsceneFrame calm = t.sample(true);
        check(calm.shake == 0f, "reduced motion removes shake");
        near(calm.cameraX, 100f, "reduced motion holds the camera on its final framing");
        t.update(2.5f);
        check(t.shotIndex() == 1, "time carries over into the next shot");
        check(t.sample(false).fade > 0f && t.sample(true).fade > 0f, "fades remain with reduced motion");
    }

    private static void loaderRejectsBadScripts() {
        rejects(SAMPLE.replace("\"type\":\"fade\"", "\"type\":\"explode\""), "explode");
        rejects(SAMPLE.replace("\"sprite\":\"hero\"", "\"sprite\":\"ghost\""), "ghost");
        rejects(SAMPLE.replace("\"duration\":4", "\"duration\":0"), "duration");
        rejects(SAMPLE.replace("\"sound\":\"hit\"}", "\"sound\":\"nope\"}"), "nope");
        rejects(SAMPLE.replace("\"at\":1,\"sound\"", "\"at\":9,\"sound\""), "'at'");
        rejects(SAMPLE.replace("\"frames\":[0,1]", "\"frames\":[99]"), "frame 99");
        rejects(SAMPLE.replace("\"ease\":\"linear\"", "\"ease\":\"wobble\""), "wobble");
        try {
            CutsceneLoader.parse(SAMPLE, path -> !path.equals("hero.png"));
        } catch (IllegalArgumentException e) {
            check(e.getMessage().contains("hero.png"), "missing file is named");
            return;
        }
        throw new AssertionError("missing file accepted");
    }

    private static void shippedScript(Path assets) throws Exception {
        CutsceneScript intro = shipped(assets, "intro.json", 8, 70f, 90f);
        readable(assets, intro);
        // Ending: habitat restored, signal, descent, reunion, liftoff, credits.
        CutsceneScript ending = shipped(assets, "ending.json", 6, 65f, 85f);
        readable(assets, ending);
        check(ending.shots().get(ending.shots().size() - 1).id().equals("credits"), "the ending closes with the credits");
    }

    private static CutsceneScript shipped(Path assets, String name, int shots, float minSeconds, float maxSeconds) throws Exception {
        Path script = assets.resolve("cutscene/" + name);
        check(Files.exists(script), name + " exists at " + script.toAbsolutePath());
        CutsceneScript parsed = CutsceneLoader.parse(Files.readString(script), p -> Files.exists(assets.resolve(p)));
        check(parsed.shots().size() == shots, name + " has " + shots + " shots");
        float total = 0f;
        for (CutsceneScript.Shot shot : parsed.shots()) total += shot.duration();
        check(total >= minSeconds && total <= maxSeconds, name + " lasts " + minSeconds + "-" + maxSeconds + " s, was " + total);
        return parsed;
    }

    private static void readable(Path assets, CutsceneScript intro) throws Exception {
        Set<Integer> sans = glyphs(assets.resolve("ui/ui_sans_bold.fnt"));
        Set<Integer> mono = glyphs(assets.resolve("ui/ui_mono.fnt"));
        for (CutsceneScript.Shot shot : intro.shots()) {
            for (CutsceneCue cue : shot.cues()) {
                if (cue instanceof SubtitleCue s) {
                    covered(s.text() + s.speaker(), sans);
                    float typed = s.start() + s.text().length() / s.cps();
                    check(typed + 1.2f <= s.end() + 0.001f, "readable time after typing in " + shot.id() + ": " + s.text());
                } else if (cue instanceof TextCue text) {
                    covered(text.text(), text.style() == TextCue.Style.TERMINAL ? mono : sans);
                }
            }
        }
    }

    private static Set<Integer> glyphs(Path font) throws Exception {
        Set<Integer> ids = new HashSet<>();
        Matcher m = Pattern.compile("char id=(\\d+)").matcher(Files.readString(font));
        while (m.find()) ids.add(Integer.parseInt(m.group(1)));
        return ids;
    }

    private static void covered(String text, Set<Integer> glyphs) {
        text.codePoints().filter(c -> c != '\n').forEach(c ->
            check(glyphs.contains(c), "font has '" + Character.toString(c) + "' used in: " + text));
    }

    private static void rejects(String json, String expected) {
        try {
            CutsceneLoader.parse(json, path -> true);
        } catch (IllegalArgumentException e) {
            check(e.getMessage().contains(expected), "error names '" + expected + "': " + e.getMessage());
            return;
        }
        throw new AssertionError("bad script accepted; expected an error about " + expected);
    }

    private static void near(float actual, float expected, String message) {
        check(Math.abs(actual - expected) < 0.05f, message + " (expected " + expected + ", was " + actual + ")");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        count++;
    }
}
