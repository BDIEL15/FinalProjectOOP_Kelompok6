package com.marsreboot.habitat;

/**
 * Smooth 2D follow camera with deadzone, velocity look-ahead, smart terminal framing, cursor zoom, manual pan,
 * strict world-bounds clamping, and decaying trauma shake. Pure math (unit-testable without GL).
 */
public final class FollowCamera {
    public static final float MIN_ZOOM = 0.5f;
    private static final float ZOOM_STEP = 1.15f;
    private static final float ZOOM_RATE = 14f;
    private static final float DEADZONE_X = 24f;
    private static final float DEADZONE_Y = 15f;
    private static final float EXPLORE_FOLLOW_RATE = 7.5f;
    private static final float MODAL_PAN_RATE = 6.0f;
    private static final float LOOK_AHEAD_TIME = 0.16f;
    private static final float SHAKE_DECAY = 1.8f;
    private static final float MAX_SHAKE = 7f;

    private float focusX;
    private float focusY;
    private float camX;
    private float camY;
    private float renderX;
    private float renderY;
    private float trauma;
    private float shakeTime;
    private boolean initialized;
    private float zoom = 1f;
    private float wantedZoom = 1f; // Not clamped on resize, so a temporary window size does not lose it.
    private boolean manual;
    private boolean anchored;
    private float anchorX, anchorY, anchorFractionX, anchorFractionY;
    private HabitatWorld.Mode lastMode;

    public float camX() { return renderX; }
    public float camY() { return renderY; }
    /** Multiplier on the visible world size: below 1 is closer, above 1 shows more map. */
    public float zoom() { return zoom; }

    /** Farthest zoom that still fits completely inside the map for this window ratio. */
    public static float maxZoom(float viewWidth, float viewHeight) {
        return Math.min(HabitatWorld.WIDTH / viewWidth, HabitatWorld.HEIGHT / viewHeight);
    }

    private static float clampZoom(float value, float viewWidth, float viewHeight) {
        float max = maxZoom(viewWidth, viewHeight);
        return Math.max(Math.min(MIN_ZOOM, max), Math.min(max, value));
    }

    /** Positive notches zoom out. The given world point stays at the same place on screen. */
    public void zoomAt(float notches, float worldX, float worldY, float viewWidth, float viewHeight) {
        if (!Float.isFinite(notches) || notches == 0f || !Float.isFinite(worldX) || !Float.isFinite(worldY)) return;
        float steps = Math.max(-20f, Math.min(20f, notches));
        wantedZoom = clampZoom(clampZoom(wantedZoom, viewWidth, viewHeight) * (float) Math.pow(ZOOM_STEP, steps),
            viewWidth, viewHeight);
        anchorX = worldX;
        anchorY = worldY;
        anchorFractionX = (worldX - renderX) / (viewWidth * zoom);
        anchorFractionY = (worldY - renderY) / (viewHeight * zoom);
        anchored = true;
        manual = true;
    }

    /** Moves the view by a world-space offset and leaves it there until the player moves or the mode changes. */
    public void pan(float dx, float dy, float viewWidth, float viewHeight) {
        if (!Float.isFinite(dx) || !Float.isFinite(dy)) return;
        manual = true;
        anchored = false;
        camX = clampX(camX + dx, viewWidth * zoom);
        camY = clampY(camY + dy, viewHeight * zoom);
    }

    /** Returns to the automatic target without changing the zoom. */
    public void followPlayer() {
        manual = false;
        anchored = false;
    }

    public void resetView() {
        followPlayer();
        wantedZoom = 1f;
    }

    public void addTrauma(float amount) {
        if (Float.isFinite(amount) && amount > 0f) {
            trauma = Math.min(1f, trauma + amount);
        }
    }

    /** Base sizes are the viewport world size before zoom. */
    public void update(HabitatWorld world, float delta, float baseWidth, float baseHeight, boolean reducedMotion) {
        float ax = world.x() + HabitatWorld.PLAYER_WIDTH * 0.5f;
        float ay = world.y() + HabitatWorld.PLAYER_HEIGHT * 0.5f;
        float dt = Float.isFinite(delta) && delta > 0f ? Math.min(delta, 0.25f) : 0f;

        if (lastMode != world.mode()) {
            lastMode = world.mode();
            followPlayer();
        }
        float targetZoom = clampZoom(wantedZoom, baseWidth, baseHeight);
        if (!initialized || reducedMotion || dt <= 0f || Math.abs(targetZoom - zoom) < 0.0005f) {
            zoom = targetZoom;
        } else {
            zoom = clampZoom(zoom + (targetZoom - zoom) * (1f - (float) Math.exp(-ZOOM_RATE * dt)), baseWidth, baseHeight);
        }
        float viewWidth = baseWidth * zoom;
        float viewHeight = baseHeight * zoom;

        if (!initialized) {
            focusX = ax;
            focusY = ay;
            camX = clampX(ax, viewWidth);
            camY = clampY(ay, viewHeight);
            renderX = camX;
            renderY = camY;
            initialized = true;
            return;
        }

        // Update deadzone focus anchor around astronaut
        float dx = ax - focusX;
        float dy = ay - focusY;
        if (Math.abs(dx) > DEADZONE_X) {
            focusX += dx - Math.signum(dx) * DEADZONE_X;
        }
        if (Math.abs(dy) > DEADZONE_Y) {
            focusY += dy - Math.signum(dy) * DEADZONE_Y;
        }

        float targetX;
        float targetY;
        float rate;
        if (world.mode() == HabitatWorld.Mode.TERMINAL) {
            // The code and mission windows leave a gap slightly right of the screen centre.
            targetX = HabitatWorld.GARDEN.centerX() - viewWidth * 0.02f;
            targetY = HabitatWorld.GARDEN.centerY();
            rate = MODAL_PAN_RATE;
        } else if (world.mode() == HabitatWorld.Mode.INSPECTION) {
            targetX = (ax + HabitatWorld.Facility.PANEL.bounds.centerX()) * 0.5f;
            targetY = (ay + HabitatWorld.Facility.PANEL.bounds.centerY()) * 0.5f;
            rate = MODAL_PAN_RATE;
        } else {
            targetX = focusX + world.vx() * LOOK_AHEAD_TIME;
            targetY = focusY + world.vy() * LOOK_AHEAD_TIME * 0.85f;
            rate = EXPLORE_FOLLOW_RATE;
        }

        targetX = clampX(targetX, viewWidth);
        targetY = clampY(targetY, viewHeight);

        float alpha = (reducedMotion || dt <= 0f) ? 1f : 1f - (float) Math.exp(-rate * dt);
        if (anchored) {
            camX = anchorX - anchorFractionX * viewWidth;
            camY = anchorY - anchorFractionY * viewHeight;
            if (zoom == targetZoom) anchored = false;
        } else if (!manual) {
            camX += (targetX - camX) * alpha;
            camY += (targetY - camY) * alpha;
        }
        camX = clampX(camX, viewWidth);
        camY = clampY(camY, viewHeight);

        // Decaying trauma shake offset applied AFTER clamping follow center, then re-clamped
        float offX = 0f, offY = 0f;
        if (trauma > 0f && !reducedMotion && dt > 0f) {
            trauma = Math.max(0f, trauma - SHAKE_DECAY * dt);
            shakeTime += dt * 32f;
            float mag = trauma * trauma * MAX_SHAKE;
            offX = mag * (float) Math.sin(shakeTime * 1.7f);
            offY = mag * (float) Math.sin(shakeTime * 2.3f);
        } else if (reducedMotion) {
            trauma = 0f;
        }
        renderX = clampX(camX + offX, viewWidth);
        renderY = clampY(camY + offY, viewHeight);
    }

    private static float clampX(float cx, float viewWidth) {
        float halfW = Math.min(viewWidth * 0.5f, HabitatWorld.WIDTH * 0.5f);
        return Math.max(halfW, Math.min(HabitatWorld.WIDTH - halfW, cx));
    }

    private static float clampY(float cy, float viewHeight) {
        float halfH = Math.min(viewHeight * 0.5f, HabitatWorld.HEIGHT * 0.5f);
        return Math.max(halfH, Math.min(HabitatWorld.HEIGHT - halfH, cy));
    }
}
