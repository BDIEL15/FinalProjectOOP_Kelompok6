package com.marsreboot.content;

import java.util.List;
import java.util.Set;

public record IrrigationPuzzleConfig(
    String puzzleId,
    int rulesVersion,
    int fixtureVersion,
    int width,
    int height,
    int robotStartX,
    int robotStartY,
    int initialWaterSupply,
    int actionLimit,
    int apiCallLimit,
    Set<Integer> blockedTilePositions,
    List<List<Integer>> dryTilePositions,
    String scenarioPrefix
) {
    public IrrigationPuzzleConfig(
        String puzzleId,
        int rulesVersion,
        int fixtureVersion,
        int width,
        int height,
        int initialWaterSupply,
        int actionLimit,
        int apiCallLimit,
        List<List<Integer>> dryTilePositions
    ) {
        this(
            puzzleId,
            rulesVersion,
            fixtureVersion,
            width,
            height,
            0,
            0,
            initialWaterSupply,
            actionLimit,
            apiCallLimit,
            Set.of(),
            dryTilePositions,
            puzzleId == null ? "" : puzzleId.replace("puzzle-", "p")
        );
    }

    public IrrigationPuzzleConfig {
        if (puzzleId == null || puzzleId.isBlank()) {
            throw new IllegalArgumentException("Puzzle ID cannot be empty.");
        }

        if (scenarioPrefix == null || scenarioPrefix.isBlank()) {
            throw new IllegalArgumentException("Scenario prefix cannot be empty.");
        }

        if (rulesVersion < 1 || fixtureVersion < 1
            || width < 1 || height < 1
            || robotStartX < 0 || robotStartX >= width
            || robotStartY < 0 || robotStartY >= height
            || initialWaterSupply < 0
            || actionLimit < 1 || apiCallLimit < 1) {
            throw new IllegalArgumentException("Invalid irrigation configuration.");
        }

        if (blockedTilePositions == null) {
            throw new IllegalArgumentException("Blocked tile positions cannot be null.");
        }

        int totalTiles = width * height;
        int startIndex = robotStartY * width + robotStartX;
        for (Integer blocked : blockedTilePositions) {
            if (blocked == null || blocked < 0 || blocked >= totalTiles) {
                throw new IllegalArgumentException("Invalid blocked tile position.");
            }
            if (blocked == startIndex) {
                throw new IllegalArgumentException("Robot start tile cannot be blocked.");
            }
        }
        blockedTilePositions = Set.copyOf(blockedTilePositions);

        if (dryTilePositions == null || dryTilePositions.isEmpty()) {
            throw new IllegalArgumentException("At least one scenario is required.");
        }

        for (List<Integer> positions : dryTilePositions) {
            if (positions == null) {
                throw new IllegalArgumentException("Dry tile positions cannot be null.");
            }

            for (Integer position : positions) {
                if (position == null || position < 0 || position >= totalTiles) {
                    throw new IllegalArgumentException("Invalid dry tile position.");
                }
                if (blockedTilePositions.contains(position)) {
                    throw new IllegalArgumentException("Dry tile cannot be blocked.");
                }
            }
        }

        dryTilePositions = dryTilePositions.stream()
            .map(List::copyOf)
            .toList();
    }
}
