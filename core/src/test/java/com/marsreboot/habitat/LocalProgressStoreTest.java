package com.marsreboot.habitat;

import com.marsreboot.robot.RobotSimulation;
import com.marsreboot.runtime.PuzzleDefinition;
import com.marsreboot.runtime.RunCoordinator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Verifies local progress encoding/decoding and RunCoordinator restore without OpenGL. */
public final class LocalProgressStoreTest {

    private static int checks;

    public static void main(String[] args) {
        check("guest".equals(LocalProgressStore.profileKey(null)), "null user maps to guest");
        check("guest".equals(LocalProgressStore.profileKey("   ")), "blank user maps to guest");
        check("user_nadzira".equals(LocalProgressStore.profileKey("  Nadzira ")), "username normalized");

        Set<PuzzleDefinition> saved = EnumSet.of(PuzzleDefinition.ONE, PuzzleDefinition.TWO, PuzzleDefinition.B1);
        String encoded = LocalProgressStore.encodeCompleted(saved);
        check("P1,P2,B1".equals(encoded), "encoded completed codes in enum order");

        Set<PuzzleDefinition> decoded = LocalProgressStore.decodeCompleted(encoded);
        check(decoded.equals(saved), "decoded set matches saved set");

        Set<PuzzleDefinition> dirty = LocalProgressStore.decodeCompleted(" p1 , INVALID , , p3 , b1 ");
        check(dirty.equals(EnumSet.of(PuzzleDefinition.ONE, PuzzleDefinition.THREE, PuzzleDefinition.B1)),
            "corrupted or unknown tokens are ignored safely");
        check(LocalProgressStore.decodeCompleted("").isEmpty(), "empty string decodes empty");

        // Disabled store never throws and stays empty when Gdx.app is absent.
        LocalProgressStore disabled = LocalProgressStore.disabled();
        disabled.saveCompleted("nadzira", saved);
        disabled.saveDraft("nadzira", PuzzleDefinition.ONE, "harvest()");
        check(disabled.loadCompleted("nadzira").isEmpty(), "disabled store stays empty");
        check(disabled.loadDrafts("nadzira").isEmpty(), "disabled drafts stay empty");

        // Restoring completed puzzles unlocks dependent puzzles in RunCoordinator.
        RunCoordinator.Bridge noopBridge = (src, gen, cancelled, ready) ->
            new RunCoordinator.Execution(RunCoordinator.Status.SUCCESS,
                new RobotSimulation(PuzzleDefinition.ONE.fixture(0)).snapshot(), List.of(), "", "ok");
        try (RunCoordinator coordinator = new RunCoordinator(noopBridge)) {
            check(!coordinator.isUnlocked(PuzzleDefinition.TWO), "P2 starts locked");
            coordinator.restoreCompleted(EnumSet.of(PuzzleDefinition.ONE, PuzzleDefinition.TWO));
            check(coordinator.isCompleted(PuzzleDefinition.ONE), "P1 restored as completed");
            check(coordinator.isCompleted(PuzzleDefinition.TWO), "P2 restored as completed");
            check(coordinator.isUnlocked(PuzzleDefinition.THREE), "P3 unlocked by restored P2");
            check(!coordinator.isUnlocked(PuzzleDefinition.FOUR), "P4 stays locked until P3 completed");
            check(coordinator.view().completed(), "current view reflects restored P1 completion");
            check(coordinator.selectPuzzle(PuzzleDefinition.THREE), "player can jump straight to unlocked P3");
        }

        System.out.println("PASS: " + checks + " local progress store assertions (no OpenGL).");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("FAILED: " + message);
        }
        checks++;
    }
}
