package com.marsreboot.dialogue;

import com.marsreboot.runtime.PuzzleDefinition;
import com.marsreboot.runtime.RunCoordinator.Status;
import java.util.EnumSet;
import java.util.Set;

/**
 * Decides when puzzle conversations start. It only observes the puzzle and never changes progress.
 * Like puzzle progress, what has been shown is remembered for one habitat session.
 */
public final class PuzzleStory {
    /** Seconds between success and the ending, so the success effects can be seen. */
    public static final float ENDING_DELAY = 1.5f;

    private final DialogueScript script;
    private final DialoguePlayer player;
    private final Set<PuzzleDefinition> introduced = EnumSet.noneOf(PuzzleDefinition.class);
    private final Set<PuzzleDefinition> concluded = EnumSet.noneOf(PuzzleDefinition.class);
    private PuzzleDefinition pendingEnding;
    private float endingDelay;

    public PuzzleStory(DialogueScript script, DialoguePlayer player) {
        this.script = script;
        this.player = player;
    }

    /** Call once per frame with the current puzzle state. */
    public void update(float delta, PuzzleDefinition puzzle, Status status, boolean terminalOpen) {
        if (pendingEnding != null) {
            endingDelay -= delta;
            // A quick switch plays the ending now, before the next puzzle's introduction.
            if (endingDelay <= 0f || puzzle != pendingEnding) {
                player.play(script.after(pendingEnding));
                pendingEnding = null;
            }
        }
        if (status == Status.SUCCESS && concluded.add(puzzle)) {
            pendingEnding = puzzle;
            endingDelay = ENDING_DELAY;
        }
        if (terminalOpen && introduced.add(puzzle)) player.play(script.before(puzzle));
    }

    /** Shows a puzzle's story again; ignored while dialogue is open. */
    public void replay(PuzzleDefinition puzzle, boolean completed) {
        if (player.isActive()) return;
        player.play(script.before(puzzle));
        if (completed) player.play(script.after(puzzle));
    }
}
