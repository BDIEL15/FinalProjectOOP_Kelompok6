package com.marsreboot.cutscene;

import com.badlogic.gdx.math.Interpolation;

/** Shows a sprite, optionally animated and moving along a straight path. It disappears at its end time. */
public record SpriteCue(float start, float end, String sprite, float x, float y, float toX, float toY,
                        float width, float height, float depth, float fromScale, float toScale,
                        float fromRotation, float toRotation, float fromAlpha, float toAlpha,
                        int[] frames, float fps, boolean loop, boolean flipX, int tint, float bob,
                        Interpolation ease) implements CutsceneCue {
    @Override
    public void apply(CutsceneFrame frame, float time) {
        if (time > end) return;
        float t = ease.apply(progress(time));
        float scale = CutsceneFrame.lerp(fromScale, toScale, t);
        int step = (int) ((time - start) * fps + 0.0001f);
        CutsceneFrame.SpriteState s = new CutsceneFrame.SpriteState();
        s.sprite = sprite;
        s.frame = frames[loop ? step % frames.length : Math.min(step, frames.length - 1)];
        s.x = CutsceneFrame.lerp(x, toX, t);
        s.y = CutsceneFrame.lerp(y, toY, t);
        if (!frame.reducedMotion) s.y += (float) Math.sin(time * 2.4f) * bob;
        s.width = width * scale;
        s.height = height * scale;
        s.depth = depth;
        s.rotation = CutsceneFrame.lerp(fromRotation, toRotation, t);
        s.alpha = CutsceneFrame.lerp(fromAlpha, toAlpha, t);
        s.flipX = flipX;
        s.tint = tint;
        frame.sprites.add(s);
    }
}
