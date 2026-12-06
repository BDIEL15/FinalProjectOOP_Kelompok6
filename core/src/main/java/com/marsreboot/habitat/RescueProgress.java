package com.marsreboot.habitat;

import com.marsreboot.runtime.PuzzleDefinition;
import java.util.Set;

/**
 * How close the rescue ship is: every finished puzzle strengthens the outpost's beacon. Counts every
 * puzzle in the game (main and bonus), so it grows on its own when puzzles are added.
 */
public record RescueProgress(int done, int total) {
    public static RescueProgress of(Set<PuzzleDefinition> completed) {
        return new RescueProgress(completed.size(), PuzzleDefinition.values().length);
    }

    public float fraction() {
        return total <= 0 ? 1f : Math.min(1f, done / (float) total);
    }

    public boolean isComplete() {
        return done >= total;
    }

    public String label() {
        return isComplete() ? "KAPAL PENYELAMAT • SIAP MENJEMPUT" : "KAPAL PENYELAMAT • " + done + "/" + total;
    }
}
