package com.marsreboot.robot;

import static com.marsreboot.robot.RobotSimulation.*;

/** Success when every plant or activation target is done; the messages name the goal. */
public final class TargetEvaluation implements EvaluationStrategy {
    private final String done, missing;

    private TargetEvaluation(String done, String missing) {
        this.done = done;
        this.missing = missing;
    }

    public static TargetEvaluation planting() {
        return new TargetEvaluation("Semua petak tanam sudah ditanami.", "Masih ada petak tanam yang kosong.");
    }

    public static TargetEvaluation activation() {
        return new TargetEvaluation("Semua target sudah diaktifkan.", "Masih ada target yang belum diaktifkan.");
    }

    @Override public Evaluation evaluate(Snapshot snapshot) {
        boolean complete = snapshot.remainingTargets().isEmpty();
        return new Evaluation(complete ? Outcome.SUCCESS : Outcome.INCOMPLETE, complete ? done : missing);
    }
}
