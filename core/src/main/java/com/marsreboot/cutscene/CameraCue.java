package com.marsreboot.cutscene;

import com.badlogic.gdx.math.Interpolation;

/** Pans (x, y) and dollies (z, positive moves in) the camera. */
public record CameraCue(float start, float end, float fromX, float fromY, float fromZ,
                        float toX, float toY, float toZ, Interpolation ease) implements CutsceneCue {
    @Override
    public void apply(CutsceneFrame frame, float time) {
        float t = frame.reducedMotion ? 1f : ease.apply(progress(time));
        frame.cameraX = CutsceneFrame.lerp(fromX, toX, t);
        frame.cameraY = CutsceneFrame.lerp(fromY, toY, t);
        frame.cameraZ = CutsceneFrame.lerp(fromZ, toZ, t);
    }
}
