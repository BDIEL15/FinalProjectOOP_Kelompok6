package com.marsreboot.content;

import java.util.ArrayList;
import java.util.List;

public class GridPuzzleFactory extends PuzzleFactory<GridPuzzleConfig> {

    @Override
    public PuzzleDefinition createPuzzle(GridPuzzleConfig config) {
        List<ScenarioFixture> scenarios = new ArrayList<>();
        for (int i = 0; i < config.targetsPerScenario().size(); i++) {
            List<TileFixture> tiles = new ArrayList<>();
            for (int y = 0; y < config.height(); y++) {
                for (int x = 0; x < config.width(); x++) {
                    boolean passable = !config.blockedTilePositions().contains(y * config.width() + x);
                    tiles.add(new TileFixture(x, y, passable, TileFixture.CropState.EMPTY, false));
                }
            }
            List<Integer> targets = config.targetsPerScenario().get(i);
            boolean plant = config.goal() == GridPuzzleConfig.Goal.PLANT;
            scenarios.add(new ScenarioFixture(
                config.scenarioPrefix() + "-" + (char) ('a' + i),
                config.width(), config.height(),
                config.robotStartX(), config.robotStartY(),
                0, config.actionLimit(), config.apiCallLimit(),
                tiles,
                plant ? targets : List.of(),
                plant ? List.of() : targets));
        }
        return new PuzzleDefinition(config.puzzleId(), config.rulesVersion(), config.fixtureVersion(),
            scenarios, new ScenarioGoal(0, 0));
    }
}
