package com.marsreboot.content;

import java.util.List;
import java.util.Set;

/**
 * A map puzzle whose goal is planting seeds or activating targets (valves, doors, pumps).
 * Walls are the same in every scenario; only the targets change. Indices are {@code y * width + x}.
 */
public record GridPuzzleConfig(
    String puzzleId,
    int rulesVersion,
    int fixtureVersion,
    int width,
    int height,
    int robotStartX,
    int robotStartY,
    int actionLimit,
    int apiCallLimit,
    Set<Integer> blockedTilePositions,
    Goal goal,
    List<List<Integer>> targetsPerScenario,
    String scenarioPrefix
) {
    public enum Goal { PLANT, ACTIVATE }

    public GridPuzzleConfig {
        if (puzzleId == null || puzzleId.isBlank() || scenarioPrefix == null || scenarioPrefix.isBlank()) {
            throw new IllegalArgumentException("Puzzle ID and scenario prefix cannot be empty.");
        }
        if (goal == null || targetsPerScenario == null || targetsPerScenario.isEmpty()) {
            throw new IllegalArgumentException("Grid puzzle needs a goal and at least one scenario.");
        }
        blockedTilePositions = Set.copyOf(blockedTilePositions);
        targetsPerScenario = targetsPerScenario.stream().map(List::copyOf).toList();
        int start = robotStartY * width + robotStartX;
        for (List<Integer> targets : targetsPerScenario) {
            if (targets.isEmpty()) throw new IllegalArgumentException("Each scenario needs a target.");
            for (int index : targets) {
                if (index < 0 || index >= width * height || blockedTilePositions.contains(index)) {
                    throw new IllegalArgumentException("Target " + index + " is not a passable tile.");
                }
                if (goal == Goal.PLANT && index == start) {
                    throw new IllegalArgumentException("A plant target cannot be the start tile.");
                }
            }
        }
    }
}
