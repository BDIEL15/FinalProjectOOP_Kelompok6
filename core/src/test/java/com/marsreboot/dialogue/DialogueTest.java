package com.marsreboot.dialogue;

import com.marsreboot.dialogue.DialogueScript.Line;
import com.marsreboot.dialogue.DialogueScript.Speaker;
import com.marsreboot.runtime.PuzzleDefinition;
import com.marsreboot.runtime.RunCoordinator.Status;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dependency-free checks of puzzle dialogue content, playback and triggers (no OpenGL or Python). */
public final class DialogueTest {
    private static final int MAX_LINE = 130;
    private static int count;

    public static void main(String[] args) throws Exception {
        Path assets = Path.of(args.length > 0 ? args[0] : "assets");
        String json = Files.readString(assets.resolve("dialogue/puzzles.json"));
        DialogueScript script = DialogueLoader.parse(json);
        content(script, assets);
        rejectsBadScripts(json);
        playback();
        triggers(script);
        replay(script);
        System.out.println("PASS: " + count + " dialogue content, playback and trigger assertions.");
    }

    private static void content(DialogueScript script, Path assets) throws Exception {
        Set<Integer> glyphs = new HashSet<>();
        Matcher m = Pattern.compile("char id=(\\d+)").matcher(Files.readString(assets.resolve("ui/ui_sans_bold.fnt")));
        while (m.find()) glyphs.add(Integer.parseInt(m.group(1)));

        for (PuzzleDefinition puzzle : PuzzleDefinition.values()) {
            List<Line> before = script.before(puzzle);
            List<Line> after = script.after(puzzle);
            check(before.size() >= 5 && before.size() <= 7, puzzle + " has a 5-7 line introduction");
            check(after.size() >= 2 && after.size() <= 4, puzzle + " has a 2-4 line ending");
            for (List<Line> part : List.of(before, after)) {
                check(part.stream().map(Line::speaker).distinct().count() == 2, puzzle + " is a two-way conversation");
                for (Line line : part) {
                    check(line.text().length() <= MAX_LINE, "line is short enough: " + line.text());
                    check(!line.text().contains("{") && !line.text().contains("}"), "no placeholder left: " + line.text());
                    line.text().codePoints().forEach(c -> check(glyphs.contains(c), "font has '" + Character.toString(c) + "'"));
                }
            }
            String all = text(before) + " " + text(after);
            check(all.contains(puzzle.actionLimit() + " aksi"), puzzle + " states its real action limit");
            if (puzzle.watering()) {
                check(all.contains(puzzle.fixture().waterSupply() + " unit"), puzzle + " states its real water supply");
                check(all.contains(Integer.toString(puzzle.scenarioCount())), puzzle + " states its real scenario count");
            } else if (puzzle.harvesting()) {
                check(all.contains(puzzle.targetCount() + " tanaman matang"), puzzle + " states its real target count");
            } else {
                check(all.contains(Integer.toString(puzzle.scenarioCount())), puzzle + " states its real scenario count");
            }
            String squeezed = all.replaceAll("\\s+", "");
            check(!squeezed.contains(puzzle.reference().replaceAll("\\s+", "")), puzzle + " does not reveal its solution");
        }
        check(text(script.before(PuzzleDefinition.ONE)).contains("move(\"east\")"), "P1 teaches move");
        check(!PuzzleDefinition.ONE.starter().equals(PuzzleDefinition.ONE.reference())
            && text(script.before(PuzzleDefinition.ONE)).contains("belum lengkap"), "P1 says its starter code is incomplete");
        check(text(script.before(PuzzleDefinition.TWO)).contains("range("), "P2 teaches loops");
        check(text(script.before(PuzzleDefinition.THREE)).contains("can_harvest()"), "P3 teaches its sensor");
        check(text(script.before(PuzzleDefinition.FOUR)).contains("needs_water()"), "P4 teaches its sensor");
        check(!text(script.after(PuzzleDefinition.FIVE)).contains("P6"), "P5 does not promise a missing puzzle");
    }

    private static void rejectsBadScripts(String json) {
        rejects(json.replaceFirst("\"ROVER\"", "\"KRU\""), "KRU");
        rejects(json.replaceFirst("\"curious\"", "\"sleepy\""), "sleepy");
        rejects(json.replaceFirst("\\{targets}", "{oxygen}"), "oxygen");
        rejects(json.replaceFirst("\"FIVE\"", "\"SIX\""), "SIX");
        rejects(json.replaceFirst("\"FIVE\"", "\"FOUR\""), "FOUR");
        rejects("{\"puzzles\":{}}", "ONE");
        rejects("{}", "puzzles");
    }

    private static void rejects(String json, String expected) {
        try {
            DialogueLoader.parse(json);
        } catch (IllegalArgumentException e) {
            check(e.getMessage().contains(expected), "error names '" + expected + "': " + e.getMessage());
            return;
        }
        throw new AssertionError("bad script accepted; expected an error about " + expected);
    }

    private static Line line(String text) {
        return new Line(Speaker.ROVER, "normal", text);
    }

    private static void playback() {
        for (int fps : new int[] {30, 60, 144}) {
            DialoguePlayer p = new DialoguePlayer(() -> {});
            p.play(List.of(line("0123456789012345678901234567890123456789012345678901234567890123456789")));
            for (int i = 0; i < fps; i++) p.update(1f / fps);
            check(Math.abs(p.visibleChars() - DialoguePlayer.CHARS_PER_SECOND) <= 1, "typing speed is the same at " + fps + " fps");
        }
        int[] blips = new int[1];
        DialoguePlayer p = new DialoguePlayer(() -> blips[0]++);
        check(!p.isActive(), "starts idle");
        p.advance();
        p.skip();
        p.play(List.of());
        check(!p.isActive(), "idle controls and empty conversations do nothing");
        p.play(List.of(line("satu"), line("dua")));
        p.play(List.of(line("tiga")));
        check(p.line().text().equals("satu"), "a new conversation waits for the current one");
        p.advance();
        check(p.line().text().equals("satu") && p.visibleChars() == 4 && !p.isTyping(), "first press completes the text");
        p.advance();
        check(p.line().text().equals("dua") && p.visibleChars() == 0, "second press shows the next line");
        p.update(30f);
        check(p.line().text().equals("dua") && !p.isTyping(), "lines wait for the player");
        check(blips[0] == 1, "typing blips");
        p.skip();
        check(p.isActive() && p.line().text().equals("tiga"), "skip ends only the current conversation");
        p.advance();
        p.advance();
        check(!p.isActive(), "playback ends after the last line");
        p.advance();
        check(!p.isActive(), "extra input after the end does nothing");
    }

    private static void triggers(DialogueScript script) {
        DialoguePlayer p = new DialoguePlayer(() -> {});
        PuzzleStory story = new PuzzleStory(script, p);
        PuzzleDefinition one = PuzzleDefinition.ONE;
        PuzzleDefinition two = PuzzleDefinition.TWO;

        story.update(5f, one, Status.READY, false);
        check(!p.isActive(), "nothing plays before the terminal opens");
        story.update(0f, one, Status.READY, true);
        check(p.line() == script.before(one).get(0), "opening the terminal introduces P1");
        p.skip();
        story.update(0f, one, Status.READY, false);
        story.update(0f, one, Status.READY, true);
        check(!p.isActive(), "the introduction plays once");

        for (Status status : Status.values()) {
            if (status == Status.SUCCESS) continue;
            story.update(5f, one, status, true);
            check(!p.isActive(), status + " does not play the ending");
        }
        story.update(0.1f, one, Status.SUCCESS, true);
        check(!p.isActive(), "the ending leaves time for the success effects");
        story.update(PuzzleStory.ENDING_DELAY, one, Status.SUCCESS, true);
        check(p.line() == script.after(one).get(0), "the ending follows success");
        p.skip();
        story.update(5f, one, Status.READY, true);
        story.update(5f, one, Status.SUCCESS, true);
        story.update(5f, one, Status.SUCCESS, true);
        check(!p.isActive(), "the ending plays once, even after another success");

        story.update(0f, two, Status.READY, true);
        check(p.line() == script.before(two).get(0), "switching puzzle introduces it");
        p.skip();
        story.update(0f, two, Status.SUCCESS, true);
        story.update(0f, PuzzleDefinition.THREE, Status.READY, true);
        check(p.line() == script.after(two).get(0), "a quick switch still plays the old ending first");
        p.skip();
        check(p.line() == script.before(PuzzleDefinition.THREE).get(0), "then the new introduction");
        p.skip();
        check(!p.isActive(), "nothing is queued twice");
    }

    private static void replay(DialogueScript script) {
        DialoguePlayer p = new DialoguePlayer(() -> {});
        PuzzleStory story = new PuzzleStory(script, p);
        PuzzleDefinition one = PuzzleDefinition.ONE;
        story.update(0f, one, Status.READY, true);
        story.replay(one, false);
        p.skip();
        check(!p.isActive(), "replay is ignored while dialogue is open");
        story.replay(one, false);
        p.skip();
        check(!p.isActive(), "an unsolved puzzle replays only its introduction");
        story.replay(one, true);
        p.skip();
        check(p.line() == script.after(one).get(0), "a solved puzzle also replays its ending");
        p.skip();
        story.update(0.1f, one, Status.SUCCESS, true);
        story.update(PuzzleStory.ENDING_DELAY, one, Status.SUCCESS, true);
        check(p.line() == script.after(one).get(0), "replay does not use up the first ending");
    }

    private static String text(List<Line> lines) {
        StringBuilder all = new StringBuilder();
        for (Line line : lines) all.append(line.text()).append('\n');
        return all.toString();
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        count++;
    }
}
