package com.marsreboot.habitat;

import java.util.List;

/**
 * Astronaut exploration, smooth velocity physics, Mars-gravity jumps, outpost colliders, and Rover click hit-testing.
 * Contains no Python simulation rules, action costs, or rendering dependencies.
 */
public final class HabitatWorld {
    public static final float WIDTH = 1680f, HEIGHT = 1040f;
    public static final float CAMERA_WIDTH = 960f, CAMERA_HEIGHT = 600f;
    public static final float PLAYER_WIDTH = 28f, PLAYER_HEIGHT = 32f;
    public static final float SPEED = 210f;
    public static final float ACCEL_RATE = 18f, DECEL_RATE = 15f;
    public static final float INTERACTION_RANGE = 82f;
    private static final float FIXED_STEP = 1f / 120f;

    /** Jump physics use real units: about 0.98 m high and 1.46 s long on Mars (0.37 m and 0.55 s on Earth). */
    public static final float MARS_GRAVITY = 3.71f; // m/s2
    public static final float JUMP_SPEED = 2.7f;    // m/s at takeoff
    public static final float UNITS_PER_METER = 24f;
    private static final float AIR_CONTROL_RATE = 1.5f;
    private static final float JUMP_BUFFER = 0.12f;

    public record Box(float x, float y, float width, float height) {
        public float right() { return x + width; }
        public float top() { return y + height; }
        public float centerX() { return x + width * 0.5f; }
        public float centerY() { return y + height * 0.5f; }
        public boolean contains(float px, float py, float pad) {
            return px >= x - pad && px <= right() + pad && py >= y - pad && py <= top() + pad;
        }
    }

    public enum Mode { EXPLORING, INSPECTION, TERMINAL }

    public enum Emote {
        CHEER("Yeyyy", 2.4f, 1),
        WAVE("Menunjuk", 2.2f, 2),
        DIZZY("Pusing", 2.6f, 0),
        REST("Tepar", 3.2f, 2);

        public final String label;
        public final float duration;
        public final int iconFrame;

        Emote(String label, float duration, int iconFrame) {
            this.label = label;
            this.duration = duration;
            this.iconFrame = iconFrame;
        }
    }

    public enum Facility {
        PANEL("Panel Telemetri & Bio-Dome", new Box(510f, 680f, 96f, 52f)),
        ROVER("Rover Bio-Dome", new Box(960f, 360f, 360f, 200f));

        public final String label;
        public final Box bounds;

        Facility(String label, Box bounds) {
            this.label = label;
            this.bounds = bounds;
        }
    }

    public static final Box FLOOR = new Box(64f, 64f, 1552f, 912f);
    public static final Box HAB_AIRLOCK = new Box(110f, 480f, 190f, 140f);
    public static final Box SOLAR_WING = new Box(150f, 760f, 220f, 92f);
    public static final Box PARTITION = new Box(650f, 340f, 44f, 300f);
    public static final Box PUMP_STATION = new Box(1390f, 760f, 140f, 116f);
    public static final Box GARDEN = Facility.ROVER.bounds;

    private final List<Box> colliders = List.of(
        HAB_AIRLOCK,
        SOLAR_WING,
        PARTITION,
        PUMP_STATION,
        GARDEN,
        Facility.PANEL.bounds
    );

    private float x = 220f, y = 320f;
    private float vx, vy;
    private float facingX = 1f, facingY = 0f;
    private Mode mode = Mode.EXPLORING;
    private Emote activeEmote;
    private float emoteElapsed;
    private boolean airborne;
    private float jumpMeters, jumpVelocity; // Height is visual; x/y stay the ground position.
    private float jumpBuffer;
    private int landingCount;

    public float x() { return x; }
    public float y() { return y; }
    public float vx() { return vx; }
    public float vy() { return vy; }
    public float facingX() { return facingX; }
    public float facingY() { return facingY; }
    public float currentSpeed() { return (float) Math.hypot(vx, vy); }
    public Mode mode() { return mode; }
    public Emote activeEmote() { return activeEmote; }
    public float emoteElapsed() { return emoteElapsed; }
    public boolean isEmoting() { return activeEmote != null; }
    public List<Box> colliders() { return colliders; }
    public boolean isAirborne() { return airborne; }
    /** Height above the ground position, in world units. */
    public float jumpHeight() { return jumpMeters * UNITS_PER_METER; }
    /** Increases on every landing, so presentation effects never miss one. */
    public int landingCount() { return landingCount; }

    /** Starts a jump. A press just before landing is remembered briefly and used once. */
    public boolean jump() {
        if (mode != Mode.EXPLORING) return false;
        if (airborne) {
            jumpBuffer = JUMP_BUFFER;
            return false;
        }
        cancelEmote();
        airborne = true;
        jumpVelocity = JUMP_SPEED;
        jumpBuffer = 0f;
        return true;
    }

    private void advanceJump(float step) {
        if (!airborne) return;
        jumpBuffer = Math.max(0f, jumpBuffer - step);
        jumpMeters += jumpVelocity * step - 0.5f * MARS_GRAVITY * step * step;
        jumpVelocity -= MARS_GRAVITY * step;
        if (jumpMeters > 0f || jumpVelocity > 0f) return;
        jumpMeters = 0f;
        jumpVelocity = 0f;
        airborne = false;
        landingCount++;
        if (jumpBuffer > 0f) jump();
        jumpBuffer = 0f;
    }

    public void playEmote(Emote emote) {
        if (mode != Mode.EXPLORING || emote == null || airborne) return;
        vx = 0f;
        vy = 0f;
        activeEmote = emote;
        emoteElapsed = 0f;
    }

    public void cancelEmote() {
        activeEmote = null;
        emoteElapsed = 0f;
    }

    public Box playerBounds() {
        return new Box(x, y, PLAYER_WIDTH, PLAYER_HEIGHT);
    }

    public boolean isPlayerHit(float worldX, float worldY) {
        return !airborne && playerBounds().contains(worldX, worldY, 14f);
    }

    public void move(float horizontal, float vertical, float delta) {
        if (!Float.isFinite(delta) || delta <= 0f) return;
        if (mode != Mode.EXPLORING) {
            vx = 0f;
            vy = 0f;
            cancelEmote();
            // Opening a panel in the air still lets the astronaut land.
            for (float left = Math.min(delta, 10f); airborne && left > 1e-6f; left -= FIXED_STEP) {
                advanceJump(Math.min(left, FIXED_STEP));
            }
            return;
        }
        float inputLen = (float) Math.hypot(horizontal, vertical);
        float targetVx = 0f;
        float targetVy = 0f;
        if (Float.isFinite(inputLen) && inputLen > 0f) {
            cancelEmote();
            float scale = SPEED / Math.max(1f, inputLen);
            targetVx = horizontal * scale;
            targetVy = vertical * scale;
            facingX = horizontal / inputLen;
            facingY = vertical / inputLen;
        } else if (activeEmote != null) {
            emoteElapsed += Math.min(delta, 10f);
            if (emoteElapsed >= activeEmote.duration) {
                cancelEmote();
            }
        }

        // Sub-step exponential acceleration & deceleration so curves stay frame-rate independent.
        float remaining = Math.min(delta, 10f);
        while (remaining > 1e-6f) {
            float step = Math.min(remaining, FIXED_STEP);
            // Momentum carries through the air; steering there is weak and braking needs the ground.
            float rate = airborne ? (inputLen > 0f ? AIR_CONTROL_RATE : 0f) : (inputLen > 0f ? ACCEL_RATE : DECEL_RATE);
            advanceJump(step);
            float alpha = 1f - (float) Math.exp(-rate * step);
            vx += (targetVx - vx) * alpha;
            vy += (targetVy - vy) * alpha;
            if (!airborne && inputLen == 0f && Math.hypot(vx, vy) < 0.8f) {
                vx = 0f;
                vy = 0f;
                break;
            }
            moveX(vx * step);
            moveY(vy * step);
            remaining -= step;
        }
    }

    // Axis sweeps clamp at the first surface, even if one frame spans an entire wall.
    private void moveX(float dx) {
        if (dx == 0f) return;
        float prevX = x;
        float next = Math.max(FLOOR.x, Math.min(FLOOR.right() - PLAYER_WIDTH, x + dx));
        for (Box box : colliders) {
            if (y < box.top() && y + PLAYER_HEIGHT > box.y) {
                if (dx > 0 && x + PLAYER_WIDTH <= box.x) next = Math.min(next, box.x - PLAYER_WIDTH);
                if (dx < 0 && x >= box.right()) next = Math.max(next, box.right());
            }
        }
        x = next;
        if (Math.abs(x - prevX) < Math.abs(dx) * 0.25f) {
            vx = 0f;
        }
    }

    private void moveY(float dy) {
        if (dy == 0f) return;
        float prevY = y;
        float next = Math.max(FLOOR.y, Math.min(FLOOR.top() - PLAYER_HEIGHT, y + dy));
        for (Box box : colliders) {
            if (x < box.right() && x + PLAYER_WIDTH > box.x) {
                if (dy > 0 && y + PLAYER_HEIGHT <= box.y) next = Math.min(next, box.y - PLAYER_HEIGHT);
                if (dy < 0 && y >= box.top()) next = Math.max(next, box.top());
            }
        }
        y = next;
        if (Math.abs(y - prevY) < Math.abs(dy) * 0.25f) {
            vy = 0f;
        }
    }

    public Facility nearbyFacility() {
        Facility nearest = null;
        float best = INTERACTION_RANGE * INTERACTION_RANGE;
        float cx = x + PLAYER_WIDTH * 0.5f, cy = y + PLAYER_HEIGHT * 0.5f;
        for (Facility facility : Facility.values()) {
            Box b = facility.bounds;
            float dx = cx - Math.max(b.x, Math.min(b.right(), cx));
            float dy = cy - Math.max(b.y, Math.min(b.top(), cy));
            float distance = dx * dx + dy * dy;
            if (distance <= best) {
                nearest = facility;
                best = distance;
            }
        }
        return nearest;
    }

    public void interact() {
        if (mode != Mode.EXPLORING) return;
        Facility target = nearbyFacility();
        if (target == Facility.PANEL) {
            openPanelInspection();
        } else if (target == Facility.ROVER) {
            openRoverTerminal();
        }
    }

    public void openRoverTerminal() {
        if (mode != Mode.EXPLORING) return;
        vx = 0f;
        vy = 0f;
        cancelEmote();
        mode = Mode.TERMINAL;
    }

    public void openPanelInspection() {
        if (mode != Mode.EXPLORING) return;
        vx = 0f;
        vy = 0f;
        cancelEmote();
        mode = Mode.INSPECTION;
    }

    public void closePanel() {
        vx = 0f;
        vy = 0f;
        mode = Mode.EXPLORING;
    }

    /** Shared ground-truth grid bed metrics inside Bio-Dome GARDEN so renderer, click hit-tests, and tests match. */
    public static Box hydroCellBox(int cellX, int cellY, int cols) {
        return hydroCellBox(cellX, cellY, cols, 1);
    }

    public static Box hydroCellBox(int cellX, int cellY, int cols, int rows) {
        int safeCols = Math.max(1, cols);
        int safeRows = Math.max(1, rows);
        if (safeRows <= 1) {
            float cellW = safeCols <= 2 ? 124f : 82f;
            float cellH = 104f;
            float gap = safeCols <= 2 ? 28f : 12f;
            float totalW = safeCols * cellW + (safeCols - 1) * gap;
            float startX = GARDEN.x + (GARDEN.width - totalW) * 0.5f;
            float startY = GARDEN.y + 52f + cellY * (cellH + 14f);
            return new Box(startX + cellX * (cellW + gap), startY, cellW, cellH);
        }
        float padX = 18f;
        float padY = 12f;
        float gapX = 10f;
        float gapY = 8f;
        float cellW = Math.min(44f, (GARDEN.width - padX * 2f - (safeCols - 1) * gapX) / safeCols);
        float cellH = Math.min(34f, (GARDEN.height - padY * 2f - (safeRows - 1) * gapY) / safeRows);
        float totalW = safeCols * cellW + (safeCols - 1) * gapX;
        float totalH = safeRows * cellH + (safeRows - 1) * gapY;
        float startX = GARDEN.x + (GARDEN.width - totalW) * 0.5f;
        float startY = GARDEN.y + (GARDEN.height - totalH) * 0.5f;
        return new Box(startX + cellX * (cellW + gapX), startY + cellY * (cellH + gapY), cellW, cellH);
    }

    /** Shared visual/clickable Rover bay bounds for continuous (fractional or integer) rover cell position. */
    public static Box roverBayBox(float cellX, float cellY, int cols) {
        return roverBayBox(cellX, cellY, cols, 1);
    }

    public static Box roverBayBox(float cellX, float cellY, int cols, int rows) {
        int safeCols = Math.max(1, cols);
        int safeRows = Math.max(1, rows);
        if (safeRows <= 1) {
            Box baseLeft = hydroCellBox(0, Math.round(cellY), safeCols, 1);
            Box right = hydroCellBox(Math.min(1, safeCols - 1), Math.round(cellY), safeCols, 1);
            float stepX = safeCols > 1 ? (right.x - baseLeft.x) : 0f;
            float xPos = baseLeft.x + cellX * stepX + 10f;
            float yPos = baseLeft.y + 24f;
            return new Box(xPos, yPos, 54f, 54f);
        }
        Box b00 = hydroCellBox(0, 0, safeCols, safeRows);
        Box b10 = hydroCellBox(Math.min(1, safeCols - 1), 0, safeCols, safeRows);
        Box b01 = hydroCellBox(0, Math.min(1, safeRows - 1), safeCols, safeRows);
        float stepX = safeCols > 1 ? (b10.x - b00.x) : 0f;
        float stepY = safeRows > 1 ? (b01.y - b00.y) : 0f;
        float rw = Math.min(28f, b00.width * 0.80f);
        float rh = Math.min(24f, b00.height * 0.85f);
        float cx = b00.centerX() + cellX * stepX;
        float cy = b00.centerY() + cellY * stepY;
        return new Box(cx - rw * 0.5f, cy - rh * 0.5f, rw, rh);
    }

    public static boolean isRoverHit(float worldX, float worldY, float roverCellX, float roverCellY, int cols) {
        return isRoverHit(worldX, worldY, roverCellX, roverCellY, cols, 1);
    }

    public static boolean isRoverHit(float worldX, float worldY, float roverCellX, float roverCellY, int cols, int rows) {
        return roverBayBox(roverCellX, roverCellY, cols, rows).contains(worldX, worldY, rows > 1 ? 14f : 22f);
    }
}
