package com.marsreboot.dialogue;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.marsreboot.dialogue.DialogueScript.Conversations;
import com.marsreboot.dialogue.DialogueScript.Line;
import com.marsreboot.dialogue.DialogueScript.Speaker;
import com.marsreboot.runtime.PuzzleDefinition;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads puzzle dialogue and fills placeholders such as {actions} from the puzzle itself, so the story
 * always matches the rules. Problems are reported as {@link IllegalArgumentException}.
 */
public final class DialogueLoader {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\w+)}");

    private DialogueLoader() {}

    public static DialogueScript parse(String json) {
        JsonValue entries = new JsonReader().parse(json).get("puzzles");
        require(entries != null, "dialogue needs 'puzzles'");
        Map<PuzzleDefinition, Conversations> puzzles = new EnumMap<>(PuzzleDefinition.class);
        for (JsonValue entry : entries) {
            PuzzleDefinition puzzle = choice(PuzzleDefinition.class, entry.name);
            require(!puzzles.containsKey(puzzle), "puzzle " + puzzle + " appears twice");
            puzzles.put(puzzle, new Conversations(lines(entry, "before", puzzle), lines(entry, "after", puzzle)));
        }
        for (PuzzleDefinition puzzle : PuzzleDefinition.values()) {
            require(puzzles.containsKey(puzzle), "puzzle " + puzzle + " has no dialogue");
        }
        return new DialogueScript(puzzles);
    }

    private static List<Line> lines(JsonValue entry, String part, PuzzleDefinition puzzle) {
        JsonValue values = entry.get(part);
        require(values != null && values.size > 0, "puzzle " + puzzle + " has no '" + part + "' lines");
        List<Line> lines = new ArrayList<>();
        for (JsonValue v : values) {
            Speaker speaker = choice(Speaker.class, v.getString("speaker"));
            String mood = v.getString("mood");
            require(speaker.moodIndex(mood) >= 0, speaker + " has no mood '" + mood + "'");
            lines.add(new Line(speaker, mood, fill(v.getString("text"), puzzle)));
        }
        return lines;
    }

    private static String fill(String text, PuzzleDefinition puzzle) {
        Matcher matcher = PLACEHOLDER.matcher(text);
        return matcher.replaceAll(match -> Integer.toString(switch (match.group(1)) {
            case "actions" -> puzzle.actionLimit();
            case "targets" -> puzzle.targetCount();
            case "scenarios" -> puzzle.scenarioCount();
            case "water" -> puzzle.fixture().waterSupply();
            default -> throw new IllegalArgumentException("unknown placeholder '" + match.group(1) + "'");
        }));
    }

    private static <E extends Enum<E>> E choice(Class<E> type, String name) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown " + type.getSimpleName() + " '" + name + "'", e);
        }
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException(message);
    }
}
