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

    /**
     * 7x5 root map (top row y=4, start R at (3,4)):
     * y=4: ...R...
     * y=3: ooooooo
     * y=2: ...o...
     * y=1: ...oooo
     * y=0: ...o...
     */
    private static Set<Integer> b1BlockedTiles() {
        Set<Integer> passable = Set.of(
            31,                         // y=4: (3,4)
            21, 22, 23, 24, 25, 26, 27, // y=3: (0..6,3)
            17,                         // y=2: (3,2)
            10, 11, 12, 13,             // y=1: (3..6,1)
            3                           // y=0: (3,0)
        );
        Set<Integer> blocked = new HashSet<>();
        for (int i = 0; i < 7 * 5; i++) {
            if (!passable.contains(i)) {
                blocked.add(i);
            }
        }
        return blocked;
    }
}
