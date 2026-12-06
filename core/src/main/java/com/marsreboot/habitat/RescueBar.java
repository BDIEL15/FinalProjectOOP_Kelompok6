package com.marsreboot.habitat;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;

/** Thin HUD bar for {@link RescueProgress}; the fill slides up when a puzzle is finished. */
final class RescueBar extends Widget {
    /** Ease-out speed of the fill; a step is visibly done in about 0.6 s. */
    private static final float EASE_PER_SECOND = 5f;

    private final Drawable track;
    private final Drawable fill;
    private final Drawable fullFill;
    private float shown;
    private float target;

    RescueBar(Drawable track, Drawable fill, Drawable fullFill) {
        this.track = track;
        this.fill = fill;
        this.fullFill = fullFill;
        setName("rescueBar");
    }

    /** {@code animate} slides the fill; otherwise it jumps (first load, restored progress, reduced motion). */
    void setProgress(float fraction, boolean animate) {
        target = Math.max(0f, Math.min(1f, fraction));
        if (!animate) shown = target;
    }

    float shownFraction() {
        return shown;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (shown > target || target - shown < 0.002f) shown = target;
        else shown += (target - shown) * Math.min(1f, delta * EASE_PER_SECOND);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        Color c = getColor();
        batch.setColor(c.r, c.g, c.b, c.a * parentAlpha);
        float w = getWidth();
        float h = getHeight();
        track.draw(batch, getX(), getY(), w, h);
        if (shown > 0f && w > 0f) {
            Drawable bar = target >= 1f && shown >= 1f ? fullFill : fill;
            bar.draw(batch, getX(), getY(), Math.min(w, Math.max(h + 2f, w * shown)), h);
        }
        batch.setColor(Color.WHITE);
    }

    @Override
    public float getPrefWidth() {
        return 180f;
    }

    @Override
    public float getPrefHeight() {
        return 7f;
    }
}
