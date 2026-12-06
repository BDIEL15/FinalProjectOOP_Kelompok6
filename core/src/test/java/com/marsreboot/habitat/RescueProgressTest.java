package com.marsreboot.habitat;

import com.marsreboot.runtime.PuzzleDefinition;
import java.util.EnumSet;

/** Rescue bar progress and the ending trigger; no OpenGL. */
public final class RescueProgressTest {
    private static int count;

    public static void main(String[] args) {
        int all = PuzzleDefinition.values().length;

        RescueProgress none = RescueProgress.of(EnumSet.noneOf(PuzzleDefinition.class));
        check(none.done() == 0 && none.total() == all, "total counts every puzzle, main and bonus");
        check(none.fraction() == 0f && !none.isComplete(), "a new player has an empty bar");
        check(none.label().equals("KAPAL PENYELAMAT • 0/" + all), "label shows done/total");

        RescueProgress one = RescueProgress.of(EnumSet.of(PuzzleDefinition.ONE));
        check(Math.abs(one.fraction() - 1f / all) < 1e-6f, "each puzzle adds an equal step");

        RescueProgress full = RescueProgress.of(EnumSet.allOf(PuzzleDefinition.class));
        check(full.fraction() == 1f && full.isComplete(), "all puzzles fill the bar");
        check(full.label().contains("SIAP MENJEMPUT"), "a full bar says the ship is ready");

        EndingTrigger trigger = new EndingTrigger();
        check(!trigger.update(5f, false, false), "no ending before every puzzle is done");
        check(!trigger.update(10f, true, false), "one very long frame is not a quiet moment");
        boolean early = false;
        for (int i = 0; i < 18; i++) early |= trigger.update(0.1f, true, false);
        check(!early, "still waiting just under 2 s");
        check(!trigger.update(0.1f, true, true), "the closing dialogue (busy) resets the wait");
        boolean fired = false;
        for (int i = 0; i < 25 && !fired; i++) fired = trigger.update(0.1f, true, false);
        check(fired, "starts once the habitat has been quiet long enough");
        check(!trigger.update(10f, true, false), "fires only once");

        System.out.println("PASS: " + count + " rescue progress checks.");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        count++;
    }
}
