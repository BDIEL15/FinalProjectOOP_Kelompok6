package com.marsreboot.robot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Deterministic, single-owner Java state for the candidate harvest scenario.
 * No rendering, Python interpreter, wall clock, or persistent progress lives here.
 */
public final class RobotSimulation {
    public record Position(int x, int y) { }
    public enum Crop { EMPTY, YOUNG, RIPE }
    public enum Outcome { ACTIVE, SUCCESS, INCOMPLETE, ERROR, LIMIT_EXCEEDED }

    /** Defensive copies keep resets and separate simulations independent. */
    public record Fixture(int width, int height, Position start,
                          Map<Position, Crop> crops, Set<Position> blocked,
                          Set<Position> harvestTargets, int actionLimit, int apiCallLimit,
                          Set<Position> waterTargets, int waterSupply,
                          Set<Position> plantTargets, List<Position> activateTargets) {
        public Fixture(int width,int height,Position start,Map<Position,Crop> crops,Set<Position> blocked,
                       Set<Position> harvestTargets,int actionLimit,int apiCallLimit,
                       Set<Position> waterTargets,int waterSupply) {
            this(width,height,start,crops,blocked,harvestTargets,actionLimit,apiCallLimit,waterTargets,waterSupply,Set.of(),List.of());
        }
        public Fixture(int width,int height,Position start,Map<Position,Crop> crops,Set<Position> blocked,
                       Set<Position> harvestTargets,int actionLimit,int apiCallLimit) {
            this(width,height,start,crops,blocked,harvestTargets,actionLimit,apiCallLimit,Set.of(),0);
        }
        public Fixture {
            Objects.requireNonNull(start, "start");
            crops = Map.copyOf(crops);
            blocked = Set.copyOf(blocked);
            harvestTargets = Set.copyOf(harvestTargets);
            waterTargets = Set.copyOf(waterTargets);
            plantTargets = Set.copyOf(plantTargets);
            activateTargets = List.copyOf(activateTargets);
            if (Set.copyOf(activateTargets).size() != activateTargets.size()) {
                throw new IllegalArgumentException("Activation targets must be distinct.");
            }
            if (waterSupply < 0) throw new IllegalArgumentException("Water supply cannot be negative.");
            if (width <= 0 || height <= 0 || actionLimit <= 0 || apiCallLimit <= 0) {
                throw new IllegalArgumentException("Dimensions and limits must be positive.");
            }
            if (!inside(start, width, height) || blocked.contains(start)) {
                throw new IllegalArgumentException("Robot start must be inside a passable cell.");
            }
            for (Position position : blocked) {
                if (!inside(position, width, height)) {
                    throw new IllegalArgumentException("Blocked cell outside fixture.");
                }
            }
            for (Position position : crops.keySet()) {
                if (!inside(position, width, height) || blocked.contains(position)) {
                    throw new IllegalArgumentException("Crop must be inside a passable cell.");
                }
            }
            int goals = (harvestTargets.isEmpty() ? 0 : 1) + (waterTargets.isEmpty() ? 0 : 1)
                + (plantTargets.isEmpty() ? 0 : 1) + (activateTargets.isEmpty() ? 0 : 1);
            if (goals != 1) {
                throw new IllegalArgumentException("Fixture needs exactly one goal: harvest, watering, planting or activation.");
            }
            for (Position position : plantTargets) {
                if (!inside(position,width,height) || blocked.contains(position) || crops.containsKey(position))
                    throw new IllegalArgumentException("Plant target must be an empty passable cell.");
            }
            for (Position position : activateTargets) {
                if (!inside(position,width,height) || blocked.contains(position))
                    throw new IllegalArgumentException("Activation target must be inside a passable cell.");
            }
            for (Position position : waterTargets) {
                if (!inside(position,width,height) || blocked.contains(position))
                    throw new IllegalArgumentException("Dry target must be inside a passable cell.");
            }
            for (Position position : harvestTargets) {
                if (crops.get(position) != Crop.RIPE) {
                    throw new IllegalArgumentException("Each harvest target must initially be ripe.");
                }
            }
        }

        /** Candidate p1-a from RULES; not a claim that the fixture is final. */
        public static Fixture puzzleOne() {
            Position first = new Position(0, 0);
            Position second = new Position(1, 0);
            return new Fixture(2, 1, first, Map.of(first, Crop.RIPE, second, Crop.RIPE),
                Set.of(), Set.of(first, second), 6, 1024);
        }
    }

    /** Immutable presentation/evaluation data; reading it never spends a game request. */
    public record Snapshot(Position robot, Map<Position, Crop> crops,
                           Set<Position> remainingTargets, int actionCount, int apiCallCount,
                           int moveCount, int harvestCount, int invalidHarvestCount,
                           Outcome outcome, String message, Set<Position> dryCells, int waterRemaining, int waterUsed) {
        public Snapshot(Position robot,Map<Position,Crop> crops,Set<Position> remainingTargets,
                        int actionCount,int apiCallCount,int moveCount,int harvestCount,int invalidHarvestCount,
                        Outcome outcome,String message) {
            this(robot,crops,remainingTargets,actionCount,apiCallCount,moveCount,harvestCount,invalidHarvestCount,
                 outcome,message,Set.of(),0,0);
        }
        public Snapshot {
            crops = Map.copyOf(crops);
            remainingTargets = Set.copyOf(remainingTargets);
            dryCells = Set.copyOf(dryCells);
        }
    }

    private final Fixture fixture;
    private final Map<Position, Crop> crops = new HashMap<>();
    private final Set<Position> remainingTargets = new HashSet<>();
    private final Set<Position> dryCells = new HashSet<>();
    /** Activation targets still waiting, in fixture order (get_targets() returns them in this order). */
    private final List<Position> pendingActivations = new ArrayList<>();
    private int waterRemaining, waterUsed;
    private Position robot;
    private int actionCount;
    private int apiCallCount;
    private int moveCount;
    private int harvestCount;
    private int invalidHarvestCount;
    private Outcome outcome;
    private String message;

    public RobotSimulation(Fixture fixture) {
        this.fixture = Objects.requireNonNull(fixture, "fixture");
        reset();
    }

    public boolean move(String direction) {
        beginCall();
        int dx = 0;
        int dy = 0;
        if (direction == null) throw apiError("Direction must be north/east/south/west.");
        switch (direction) {
            case "north" -> dy = 1;
            case "east" -> dx = 1;
            case "south" -> dy = -1;
            case "west" -> dx = -1;
            default -> throw apiError("Unknown direction: " + direction);
        }
        chargeAction();
        Position next = new Position(robot.x() + dx, robot.y() + dy);
        if (!inside(next, fixture.width(), fixture.height()) || fixture.blocked().contains(next)) {
            message = "Jalur terhalang atau di luar grid.";
            return false;
        }
        robot = next;
        moveCount++;
        message = "Robot bergerak " + direction + ".";
        return true;
    }

    public boolean harvest() {
        beginCall();
        chargeAction();
        Crop crop = crops.getOrDefault(robot, Crop.EMPTY);
        if (crop != Crop.RIPE) {
            if (crop == Crop.YOUNG) invalidHarvestCount++;
            message = crop == Crop.YOUNG ? "Tanaman belum matang." : "Tidak ada tanaman siap panen.";
            return false;
        }
        crops.put(robot, Crop.EMPTY);
        if (fixture.harvestTargets().contains(robot)) remainingTargets.remove(robot);
        harvestCount++;
        message = "Tanaman dipanen.";
        return true;
    }

    public boolean canHarvest() {
        beginCall();
        return crops.getOrDefault(robot, Crop.EMPTY) == Crop.RIPE;
    }

    /** Sensors read Java's state, never the renderer or the Python namespace. */
    public boolean needsWater() { beginCall(); return dryCells.contains(robot); }

    public boolean water() {
        beginCall(); chargeAction();
        if (waterRemaining == 0) { message = "Air habis; tidak ada air yang dipakai."; return false; }
        waterRemaining--; waterUsed++;
        boolean wasDry = dryCells.remove(robot);
        if (wasDry) remainingTargets.remove(robot);
        message = wasDry ? "Petak disiram menjadi lembap." : "Petak sudah lembap; satu unit air tetap terpakai.";
        return true;
    }

    /** Plants a seed on a plant target that is still empty. */
    public boolean plant() {
        beginCall(); chargeAction();
        if (!fixture.plantTargets().contains(robot) || !remainingTargets.contains(robot)) {
            message = fixture.plantTargets().contains(robot) ? "Petak ini sudah ditanami." : "Bukan petak tanam.";
            return false;
        }
        crops.put(robot, Crop.YOUNG);
        remainingTargets.remove(robot);
        message = "Bibit ditanam.";
        return true;
    }

    /** True on a plant target that has no seed yet. Free sensor. */
    public boolean canPlant() {
        beginCall();
        return fixture.plantTargets().contains(robot) && remainingTargets.contains(robot);
    }

    /** Activates the valve, door or pump under the rover. */
    public boolean activate() {
        beginCall(); chargeAction();
        if (!pendingActivations.remove(robot)) {
            message = fixture.activateTargets().contains(robot) ? "Target ini sudah aktif." : "Tidak ada yang bisa diaktifkan di sini.";
            return false;
        }
        remainingTargets.remove(robot);
        message = "Target diaktifkan.";
        return true;
    }

    /** Activation targets not yet activated, in fixture order. Free sensor. */
    public List<Position> getTargets() {
        beginCall();
        return List.copyOf(pendingActivations);
    }

    /** True for a wall or a cell outside the map. Free sensor. */
    public boolean isBlocked(int x, int y) {
        beginCall();
        Position position = new Position(x, y);
        return !inside(position, fixture.width(), fixture.height()) || fixture.blocked().contains(position);
    }

    public Position getPos() {
        beginCall();
        return robot;
    }

    /** Only normal completion evaluates the current harvest targets, never an intermediate action. */
    public Snapshot finish() { return finish(false); }

    /** Puzzle policy is evaluated only on normal completion; failed young harvests remain charged. */
    public Snapshot finish(boolean rejectYoungHarvest) {
        EvaluationStrategy goals = !fixture.waterTargets().isEmpty() ? new IrrigationEvaluation()
            : !fixture.plantTargets().isEmpty() ? TargetEvaluation.planting()
            : !fixture.activateTargets().isEmpty() ? TargetEvaluation.activation()
            : new HarvestEvaluation();
        return finish(rejectYoungHarvest ? new MatureHarvestEvaluation(goals) : goals);
    }

    /** Only the domain owner commits evaluation, and only while the scenario is active. */
    public Snapshot finish(EvaluationStrategy strategy) {
        Objects.requireNonNull(strategy, "strategy");
        if (outcome == Outcome.ACTIVE) {
            Evaluation result = Objects.requireNonNull(strategy.evaluate(snapshot()), "evaluation");
            outcome = result.outcome();
            message = result.message();
        }
        return snapshot();
    }

    public void reset() {
        robot = fixture.start();
        crops.clear();
        crops.putAll(fixture.crops());
        remainingTargets.clear();
        remainingTargets.addAll(fixture.harvestTargets());
        remainingTargets.addAll(fixture.waterTargets());
        remainingTargets.addAll(fixture.plantTargets());
        remainingTargets.addAll(fixture.activateTargets());
        pendingActivations.clear(); pendingActivations.addAll(fixture.activateTargets());
        dryCells.clear(); dryCells.addAll(fixture.waterTargets());
        waterRemaining = fixture.waterSupply(); waterUsed = 0;
        actionCount = apiCallCount = moveCount = harvestCount = invalidHarvestCount = 0;
        outcome = Outcome.ACTIVE;
        message = "Siap menjalankan percobaan baru.";
    }

    public Snapshot snapshot() {
        return new Snapshot(robot, crops, remainingTargets, actionCount, apiCallCount,
            moveCount, harvestCount, invalidHarvestCount, outcome, message, dryCells, waterRemaining, waterUsed);
    }

    private void beginCall() {
        if (outcome != Outcome.ACTIVE) throw new IllegalStateException("Scenario already finished; reset before calling API.");
        if (apiCallCount >= fixture.apiCallLimit()) throw limitError("Batas panggilan API tercapai.");
        apiCallCount++;
    }

    private void chargeAction() {
        if (actionCount >= fixture.actionLimit()) throw limitError("Batas aksi tercapai.");
        actionCount++;
    }

    private IllegalStateException limitError(String reason) {
        outcome = Outcome.LIMIT_EXCEEDED;
        message = reason;
        return new IllegalStateException(reason);
    }

    private IllegalArgumentException apiError(String reason) {
        outcome = Outcome.ERROR;
        message = reason;
        return new IllegalArgumentException(reason);
    }

    private static boolean inside(Position position, int width, int height) {
        return position.x() >= 0 && position.x() < width && position.y() >= 0 && position.y() < height;
    }
}
