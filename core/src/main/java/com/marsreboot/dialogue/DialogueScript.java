package com.marsreboot.dialogue;

import com.marsreboot.runtime.PuzzleDefinition;
import java.util.List;
import java.util.Map;

/** Validated conversations shown before and after each puzzle. */
public record DialogueScript(Map<PuzzleDefinition, Conversations> puzzles) {
    /** Speakers and their moods, in the same order as the cells of their portrait sheets. */
    public enum Speaker {
        ASTRONAUT("worried", "shocked", "despairing", "sad", "tired", "curious", "relieved", "determined"),
        ROVER("normal", "happy", "confused", "alert");

        private final List<String> moods;

        Speaker(String... moods) {
            this.moods = List.of(moods);
        }

        /** Portrait cell for a mood, or -1 when this speaker does not have it. */
        public int moodIndex(String mood) {
            return moods.indexOf(mood);
        }
    }

    public record Line(Speaker speaker, String mood, String text) {}

    public record Conversations(List<Line> before, List<Line> after) {
        public Conversations {
            before = List.copyOf(before);
            after = List.copyOf(after);
        }
    }

    public DialogueScript {
        puzzles = Map.copyOf(puzzles);
    }

    public List<Line> before(PuzzleDefinition puzzle) {
        return puzzles.get(puzzle).before();
    }

    public List<Line> after(PuzzleDefinition puzzle) {
        return puzzles.get(puzzle).after();
    }
}
