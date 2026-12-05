package com.marsreboot.habitat;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;

/** Movable, resizable workspace window that can collapse to its title bar. */
final class MarsWindow extends Window {
    static final float TITLE_HEIGHT = 36f;

    private final float minWidth;
    private final float minHeight;
    private final Drawable openBackground;
    private final Drawable minimizedBackground;
    private final Table body = new Table();
    private float openHeight;
    private boolean open;
    private boolean minimized;

    MarsWindow(String title, WindowStyle style, Drawable minimizedBackground, float minWidth, float minHeight) {
        super(title, style);
        this.minWidth = minWidth;
        this.minHeight = minHeight;
        this.openBackground = style.background;
        this.minimizedBackground = minimizedBackground;
        setVisible(false);
        setMovable(true);
        setResizable(true);
        setResizeBorder(12);
        setKeepWithinStage(false);
        // The resize zone is centred on the padding: 6 + 12/2 covers the frame, and the body stays clear of it.
        pad(TITLE_HEIGHT, 6f, 6f, 6f);
        add(body).grow().minSize(0f).pad(0f, 6f, 6f, 6f);
    }

    /** Content below the title bar. */
    Table body() { return body; }

    /** Places small controls on both sides of the title. */
    void setTitleControls(Actor[] left, Actor[] right) {
        Table bar = getTitleTable();
        bar.clearChildren();
        for (Actor control : left) bar.add(control).size(26f, 24f).padRight(4f);
        bar.add(getTitleLabel()).growX().minWidth(0f).padLeft(left.length > 0 ? 4f : 8f);
        for (Actor control : right) bar.add(control).size(26f, 24f).padLeft(4f);
    }

    /** Open is the player's choice; the window is only visible while its game mode is also active. */
    boolean isOpen() { return open; }
    boolean isMinimized() { return minimized; }

    void setOpen(boolean value) { open = value; }

    /** Keeps the title bar in place while the body collapses or returns. */
    void setMinimized(boolean value) {
        if (minimized == value) return;
        float top = getTop();
        if (value) openHeight = getHeight();
        minimized = value;
        body.setVisible(!value);
        setResizable(!value);
        setBackground(value ? minimizedBackground : openBackground);
        setHeight(value ? TITLE_HEIGHT : openHeight);
        setY(top - getHeight());
    }

    /** Keeps the whole window inside the area between the HUD and the dock. */
    void clampTo(float left, float bottom, float right, float top) {
        float width = Math.max(getMinWidth(), Math.min(right - left, getWidth()));
        float height = minimized ? TITLE_HEIGHT : Math.max(getMinHeight(), Math.min(top - bottom, getHeight()));
        float oldTop = getTop();
        if (Math.abs(width - getWidth()) > 0.5f || Math.abs(height - getHeight()) > 0.5f) {
            setSize(width, height);
            setY(oldTop - height);
        }
        setPosition(
            Math.max(left, Math.min(right - getWidth(), getX())),
            Math.max(bottom, Math.min(top - getHeight(), getY())));
    }

    @Override public float getMinWidth() { return minWidth; }
    @Override public float getMinHeight() { return minimized ? TITLE_HEIGHT : minHeight; }
}
