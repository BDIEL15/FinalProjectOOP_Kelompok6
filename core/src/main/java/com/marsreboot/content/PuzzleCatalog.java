package com.marsreboot.content;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PuzzleCatalog {

    private static final HarvestPuzzleFactory HARVEST_FACTORY =
        new HarvestPuzzleFactory();

    private static final IrrigationPuzzleFactory IRRIGATION_FACTORY =
        new IrrigationPuzzleFactory();

    private PuzzleCatalog() {
    }

    public static PuzzleDefinition createPuzzle(
        String puzzleId,
        int rulesVersion,
        int fixtureVersion
    ) {
        return switch (puzzleId) {
            case "puzzle-1" -> HARVEST_FACTORY.createPuzzle(
                new HarvestPuzzleConfig(
                    puzzleId,
                    rulesVersion,
                    fixtureVersion,
                    2,
                    2,
                    6,
                    List.of(
                        TileFixture.CropState.RIPE,
                        TileFixture.CropState.RIPE
                    )
                )
            );

            case "puzzle-2" -> HARVEST_FACTORY.createPuzzle(
                new HarvestPuzzleConfig(
                    puzzleId,
                    rulesVersion,
                    fixtureVersion,
                    4,
                    4,
                    12,
                    List.of(
                        TileFixture.CropState.RIPE,
                        TileFixture.CropState.RIPE,
                        TileFixture.CropState.RIPE,
                        TileFixture.CropState.RIPE
                    )
                )
            );

            case "puzzle-3" -> HARVEST_FACTORY.createPuzzle(
                new HarvestPuzzleConfig(
                    puzzleId,
                    rulesVersion,
                    fixtureVersion,
                    4,
                    2,
                    12,
                    List.of(
                        TileFixture.CropState.RIPE,
                        TileFixture.CropState.YOUNG,
                        TileFixture.CropState.RIPE,
                        TileFixture.CropState.YOUNG
                    )
                )
            );

            case "puzzle-4" -> IRRIGATION_FACTORY.createPuzzle(
                new IrrigationPuzzleConfig(
                    puzzleId,
                    rulesVersion,
                    fixtureVersion,
                    4,
                    1,
                    2,
                    12,
                    1024,
                    List.of(
                        List.of(0, 2),
                        List.of(1, 3)
                    )
                )
            );

            case "puzzle-5" -> IRRIGATION_FACTORY.createPuzzle(
                new IrrigationPuzzleConfig(
                    puzzleId,
                    rulesVersion,
                    fixtureVersion,
                    4,
                    1,
                    2,
                    12,
                    1024,
                    List.of(
                        List.of(0, 3),
                        List.of(1, 2),
                        List.of(2, 3)
                    )
                )
            );

            case "puzzle-6" -> IRRIGATION_FACTORY.createPuzzle(
                new IrrigationPuzzleConfig(
                    puzzleId,
                    rulesVersion,
                    fixtureVersion,
                    3,
                    2,
                    2,
                    14,
                    1024,
                    List.of(
                        List.of(1, 3),
                        List.of(0, 5)
                    )
                )
            );

            case "puzzle-7" -> IRRIGATION_FACTORY.createPuzzle(
                new IrrigationPuzzleConfig(
                    puzzleId,
                    rulesVersion,
                    fixtureVersion,
                    3,
                    2,
                    0,
                    0,
                    2,
                    14,
                    1024,
                    p7BlockedTiles(),
                    List.of(
                        List.of(idx(1, 0, 3), idx(2, 1, 3)),
                        List.of(idx(2, 0, 3), idx(1, 1, 3))
                    ),
                    "p7"
                )
            );

            case "puzzle-8" -> IRRIGATION_FACTORY.createPuzzle(
                new IrrigationPuzzleConfig(
                    puzzleId,
                    rulesVersion,
                    fixtureVersion,
                    3,
                    3,
                    0,
                    0,
                    2,
                    18,
                    1024,
                    p8BlockedTiles(),
                    List.of(
                        List.of(idx(2, 2, 3)),
                        List.of(idx(2, 0, 3))
                    ),
                    "p8"
                )
            );

            case "puzzle-9" -> IRRIGATION_FACTORY.createPuzzle(
                new IrrigationPuzzleConfig(
                    puzzleId,
                    rulesVersion,
                    fixtureVersion,
                    4,
                    2,
                    0,
                    0,
                    2,
                    18,
                    1024,
                    p9BlockedTiles(),
                    List.of(
                        List.of(idx(3, 1, 4)),
                        List.of(idx(3, 0, 4))
                    ),
                    "p9"
                )
            );

            case "puzzle-b1" -> IRRIGATION_FACTORY.createPuzzle(
                new IrrigationPuzzleConfig(
                    puzzleId,
                    rulesVersion,
                    fixtureVersion,
                    7,
                    5,
                    3,
                    4,
                    2,
                    36,
                    1024,
                    b1BlockedTiles(),
                    List.of(
                        List.of(21, 3),
                        List.of(27, 13)
                    ),
                    "b1"
                )
            );

            default -> throw new IllegalArgumentException(
                "Unknown puzzle: " + puzzleId
            );
        };
    }

    private static Set<Integer> b1BlockedTiles() {
        Set<Integer> passable = Set.of(
            31,
            21, 22, 23, 24, 25, 26, 27,
            17,
            10, 11, 12, 13,
            3
        );
        Set<Integer> blocked = new HashSet<>();
        for (int i = 0; i < 7 * 5; i++) {
            if (!passable.contains(i)) {
                blocked.add(i);
            }
        }
        return blocked;
    }

    private static int idx(int x, int y, int width) {
        return y * width + x;
    }

    private static Set<Integer> blockedExcept(int width, int height, Set<Integer> passable) {
        Set<Integer> blocked = new HashSet<>();
        for (int i = 0; i < width * height; i++) {
            if (!passable.contains(i)) {
                blocked.add(i);
            }
        }
        return blocked;
    }

    private static Set<Integer> p7BlockedTiles() {
        return blockedExcept(3, 2, Set.of(
            idx(0, 0, 3), idx(1, 0, 3), idx(2, 0, 3),
            idx(1, 1, 3), idx(2, 1, 3)
        ));
    }

    private static Set<Integer> p8BlockedTiles() {
        return blockedExcept(3, 3, Set.of(
            idx(0, 0, 3), idx(0, 1, 3), idx(0, 2, 3),
            idx(1, 1, 3), idx(2, 1, 3), idx(2, 2, 3), idx(2, 0, 3)
        ));
    }

    private static Set<Integer> p9BlockedTiles() {
        return blockedExcept(4, 2, Set.of(
            idx(0, 0, 4), idx(1, 0, 4), idx(2, 0, 4), idx(3, 0, 4),
            idx(1, 1, 4), idx(2, 1, 4), idx(3, 1, 4)
        ));
    }
}
