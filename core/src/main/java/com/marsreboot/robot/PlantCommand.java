package com.marsreboot.robot;

public record PlantCommand() implements RobotCommand {
    @Override public boolean execute(RobotSimulation simulation) { return simulation.plant(); }
}
