package com.marsreboot.content;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PuzzleCatalog {

    private static final HarvestPuzzleFactory HARVEST_FACTORY =
        new HarvestPuzzleFactory();

    private static final IrrigationPuzzleFactory IRRIGATION_FACTORY =
        new IrrigationPuzzleFactory();

    private static final GridPuzzleFactory GRID_FACTORY =
        new GridPuzzleFactory();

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

            // B2 Jalur Patroli (list + for): one winding corridor, RULES.md section 16.
            case "puzzle-b2" -> IRRIGATION_FACTORY.createPuzzle(
                new IrrigationPuzzleConfig(
                    puzzleId, rulesVersion, fixtureVersion,
                    7, 5, 0, 0, 3, 34, 1024,
                    blockedExcept(7, 5,
                        0, 1, 2, 3, 5, 6,       // y=0: Rooo.oo
                        10, 13,                 // y=1: ...o..o
                        14, 15, 16, 17, 20,     // y=2: oooo..o
                        21, 27,                 // y=3: o.....o
                        28, 29, 30, 31, 32, 33, 34), // y=4: ooooooo
                    List.of(
                        List.of(2, 21, 13),
                        List.of(10, 32, 5),
                        List.of(15, 34, 20)
                    ),
                    "b2"
                )
            );

            // B3 Sampai Mentok (while): bottom corridor with four dead-end branches north.
            case "puzzle-b3" -> IRRIGATION_FACTORY.createPuzzle(
                new IrrigationPuzzleConfig(
                    puzzleId, rulesVersion, fixtureVersion,
                    7, 5, 0, 0, 3, 52, 1024,
                    blockedExcept(7, 5,
                        0, 1, 2, 3, 4, 5, 6,    // y=0: corridor
                        7, 14, 21, 28,          // x=0: length 4
                        9, 16,                  // x=2: length 2
                        11, 18, 25,             // x=4: length 3
                        13),                    // x=6: length 1
                    List.of(
                        List.of(21, 16, 13),
                        List.of(28, 18, 3),
                        List.of(7, 25, 5)
                    ),
                    "b3"
                )
            );

            // B4 Hitung Langkah (def + return): middle row y=2 with branches north and south.
            case "puzzle-b4" -> IRRIGATION_FACTORY.createPuzzle(
                new IrrigationPuzzleConfig(
                    puzzleId, rulesVersion, fixtureVersion,
                    7, 5, 0, 2, 3, 48, 1024,
                    blockedExcept(7, 5,
                        14, 15, 16, 17, 18, 19, // y=2: x=0..5
                        22, 29, 8,              // x=1: north 2, south 1
                        24, 10, 3,              // x=3: north 1, south 2
                        26, 33, 12, 5),         // x=5: north 2, south 2
                    List.of(
                        List.of(29, 3, 12),
                        List.of(8, 24, 33),
                        List.of(22, 10, 5)
                    ),
                    "b4"
                )
            );

            // P6 Rutinitas Perawatan (def + parameter): three beds y=0, 2, 4 joined at (6,1) and (0,3).
            case "puzzle-6" -> GRID_FACTORY.createPuzzle(
                new GridPuzzleConfig(
                    puzzleId, rulesVersion, fixtureVersion,
                    7, 5, 0, 0, 34, 1024,
                    blockedExcept(7, 5,
                        0, 1, 2, 3, 4, 5, 6,        // y=0: bed 1
                        13,                         // (6,1)
                        14, 15, 16, 17, 18, 19, 20, // y=2: bed 2
                        21,                         // (0,3)
                        28, 29, 30, 31, 32, 33, 34), // y=4: bed 3
                    GridPuzzleConfig.Goal.PLANT,
                    List.of(
                        List.of(3, 19, 15, 32),
                        List.of(1, 6, 17, 34),
                        List.of(5, 14, 30, 33)
                    ),
                    "p6"
                )
            );

            // P7 Periksa Jalur Pompa (list/tuple): open 7x5 field, three valves; get_targets() lists them
            // in this fixed order, but any visiting order is accepted.
            case "puzzle-7" -> GRID_FACTORY.createPuzzle(
                new GridPuzzleConfig(
                    puzzleId, rulesVersion, fixtureVersion,
                    7, 5, 0, 0, 26, 1024,
                    Set.of(),
                    GridPuzzleConfig.Goal.ACTIVATE,
                    List.of(
                        List.of(23, 33, 13), // (2,3) (5,4) (6,1)
                        List.of(4, 29, 27),  // (4,0) (1,4) (6,3)
                        List.of(17, 28, 5)   // (3,2) (0,4) (5,0)
                    ),
                    "p7"
                )
            );

            // P8 Lorong Buntu (set + debugging): fixed maze, exit door differs per scenario.
            case "puzzle-8" -> GRID_FACTORY.createPuzzle(
                new GridPuzzleConfig(
                    puzzleId, rulesVersion, fixtureVersion,
                    7, 5, 0, 0, 90, 1024, // any correct DFS direction order fits; a DFS without a visited set does not
                    blockedExcept(7, 5,
                        28, 29, 30, 32, 33, 34, // y=4: ...#...
                        21, 23, 25, 27,         // y=3: .#.#.#.
                        14, 16, 17, 18, 20,     // y=2: .#...#.
                        7, 12, 13,              // y=1: .####..
                        0, 1, 2, 4, 5, 6),      // y=0: ...#...
                    GridPuzzleConfig.Goal.ACTIVATE,
                    List.of(List.of(34), List.of(6), List.of(32)),
                    "p8"
                )
            );

            // P9 Pulihkan Pompa Utama (queue/BFS): maze with loops, pump differs, limit = longest shortest
            // route (10) + activate(). No DFS direction order (recursive or stack) finds a shortest route here.
            case "puzzle-9" -> GRID_FACTORY.createPuzzle(
                new GridPuzzleConfig(
                    puzzleId, rulesVersion, fixtureVersion,
                    7, 5, 0, 0, 11, 1024,
                    blockedExcept(7, 5,
                        28, 29, 30, 31, 32, 33,     // y=4: ......#
                        21, 22, 23, 24, 25, 27,     // y=3: .....#.
                        14, 17, 18, 19, 20,         // y=2: .##....
                        8, 9, 10, 11, 12, 13,       // y=1: #......
                        0, 1, 2, 3, 5, 6),          // y=0: ....#..
                    GridPuzzleConfig.Goal.ACTIVATE,
                    List.of(List.of(28), List.of(14), List.of(21)), // (0,4) (0,2) (0,3)
                    "p9"
                )
            );

            default -> throw new IllegalArgumentException(
                "Unknown puzzle: " + puzzleId
            );
        };
    }

    /** Every tile of a width x height map except the listed passable indices (y*width + x). */
    private static Set<Integer> blockedExcept(int width, int height, int... passable) {
        Set<Integer> open = new HashSet<>();
        for (int index : passable) {
            if (index < 0 || index >= width * height) {
                throw new IllegalArgumentException("Tile " + index + " outside " + width + "x" + height);
            }
            open.add(index);
        }
        Set<Integer> blocked = new HashSet<>();
        for (int i = 0; i < width * height; i++) {
            if (!open.contains(i)) blocked.add(i);
        }
        return blocked;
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
