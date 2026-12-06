package com.marsreboot.robot;

public record ActivateCommand() implements RobotCommand {
    @Override public boolean execute(RobotSimulation simulation) { return simulation.activate(); }
}
