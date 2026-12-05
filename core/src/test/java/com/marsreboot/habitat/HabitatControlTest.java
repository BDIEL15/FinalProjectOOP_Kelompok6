package com.marsreboot.habitat;

import com.badlogic.gdx.Input.Keys;
import static com.marsreboot.habitat.HabitatWorld.*;

/** Headless regression suite for smooth astronaut physics, expanded outpost bounds, FollowCamera, and Rover click hit-testing. */
public final class HabitatControlTest {
    private static int passed;

    public static void main(String[] args) {
        smoothMovementAndTime();
        collisionAndExpandedBounds();
        interactionsFocusAndRoverClick();
        emotePlaybackAndCharacterHitTest();
        followCameraFramingAndClamping();
        cameraZoomPanAndReset();
        marsJumpPhysics();
        marsJumpRules();
        inputEdges();
        System.out.println("PASS: " + passed + " habitat control assertions (no OpenGL).");
    }

    private static void smoothMovementAndTime() {
        float startX = new HabitatWorld().x();
        float startY = new HabitatWorld().y();

        HabitatWorld accel = new HabitatWorld();
        accel.move(1, 0, 0.1f);
        check(accel.x() > startX && accel.vx() > 0 && accel.vx() < SPEED,
            "smooth acceleration ramps below max speed on short press: " + accel.vx());

        accel.move(1, 0, 0.4f);
        check(accel.vx() > SPEED * 0.98f, "approaches steady top speed: " + accel.vx());

        float xBeforeCoast = accel.x();
        accel.move(0, 0, 0.45f);
        check(accel.x() > xBeforeCoast && accel.currentSpeed() == 0f,
            "smooth deceleration coasts gently and settles to complete rest: " + accel.currentSpeed());

        HabitatWorld diagonal = new HabitatWorld();
        diagonal.move(1, 1, 0.6f);
        float dx = diagonal.x() - startX;
        float dy = diagonal.y() - startY;
        near(dx, dy, 0.5f, "diagonal normalized equal X/Y displacement");

        // Frame-rate independence across 30, 60, and 144 FPS
        float[] finals = new float[3];
        int[] rates = {30, 60, 144};
        for (int idx = 0; idx < rates.length; idx++) {
            HabitatWorld timed = new HabitatWorld();
            int fps = rates[idx];
            for (int i = 0; i < fps; i++) timed.move(1, 0, 1f / fps);
            finals[idx] = timed.x();
        }
        near(finals[0], finals[1], 0.5f, "30fps matches 60fps");
        near(finals[1], finals[2], 0.5f, "60fps matches 144fps");

        HabitatWorld aliasWorld = new HabitatWorld();
        HabitatInput input = new HabitatInput(aliasWorld);
        input.keyDown(Keys.W);
        input.keyDown(Keys.UP);
        input.update(0.5f);
        HabitatWorld singleKey = new HabitatWorld();
        singleKey.move(0, 1, 0.5f);
        near(aliasWorld.y(), singleKey.y(), 0.05f, "aliases do not double speed");

        float steadyY = aliasWorld.y();
        input.keyDown(Keys.S);
        input.update(0.4f); // decelerates to rest while W+S cancel
        float settledY = aliasWorld.y();
        input.update(0.2f);
        near(aliasWorld.y(), settledY, 0.05f, "opposite keys cancel cleanly once settled");
        check(settledY >= steadyY, "momentum preserves direction before resting");

        HabitatWorld cleared = new HabitatWorld();
        HabitatInput cInput = new HabitatInput(cleared);
        cInput.keyDown(Keys.D);
        cInput.update(0.3f);
        cInput.clear();
        cInput.update(0.5f); // decays to stop without held input
        float afterCoast = cleared.x();
        cInput.update(0.3f);
        near(cleared.x(), afterCoast, 0.05f, "pause/hide clears held input cleanly");

        aliasWorld.move(1, 0, Float.NaN);
        near(aliasWorld.y(), settledY, 0.05f, "invalid delta ignored");
    }

    private static void collisionAndExpandedBounds() {
        check(HabitatUi.parseErrorLine("Baris 12: NameError") == 12 && HabitatUi.parseErrorLine("Baris x") == 0
                && HabitatUi.parseErrorLine(null) == 0 && HabitatUi.parseErrorLine("Timeout") == 0,
            "error line parsed from 'Baris N:' prefix, 0 otherwise");
        boolean hintsSafe = true;
        for (var puzzle : com.marsreboot.runtime.PuzzleDefinition.values()) {
            for (int tier = 1; tier <= com.marsreboot.runtime.PuzzleDefinition.HINT_TIERS; tier++) {
                String hint = puzzle.hint(tier);
                hintsSafe &= !hint.isBlank() && !hint.contains(puzzle.reference());
            }
        }
        boolean notesOk = true;
        for (var puzzle : com.marsreboot.runtime.PuzzleDefinition.values()) {
            var notes = puzzle.logNotes();
            notesOk &= notes.size() == 3 && notes.stream().noneMatch(String::isBlank);
        }
        check(notesOk, "every puzzle has exactly three non-blank field-log notes");
        check(hintsSafe,"progressive hints are non-empty and never contain the full reference solution");
        check(WIDTH > CAMERA_WIDTH && HEIGHT > CAMERA_HEIGHT,
            "expanded outpost world exceeds single camera view");

        HabitatWorld airlockTest = new HabitatWorld();
        airlockTest.move(0, 1, 5f); // from x=220, y=320 walks north into HAB_AIRLOCK(110..300, y=480)
        near(airlockTest.y(), HAB_AIRLOCK.y() - PLAYER_HEIGHT, 0.05f, "airlock dome blocks upward approach");

        HabitatWorld partTest = new HabitatWorld();
        partTest.move(0, 1, 0.45f);
        partTest.move(1, 0, 5f);
        near(partTest.x(), PARTITION.x() - PLAYER_WIDTH, 0.05f, "cannot tunnel through conduit partition");
        partTest.move(0, 1, 0.5f);
        check(partTest.y() > 400f, "slides smoothly upward along partition wall");

        HabitatWorld bounds = new HabitatWorld();
        bounds.move(-1, 0, 10f); near(bounds.x(), FLOOR.x(), 0.05f, "west bound");
        bounds.move(0, -1, 10f); near(bounds.y(), FLOOR.y(), 0.05f, "south bound");
        bounds.move(1, 0, 15f); near(bounds.x(), FLOOR.right() - PLAYER_WIDTH, 0.05f, "east bound");
        bounds.move(0, 1, 15f); near(bounds.y(), FLOOR.top() - PLAYER_HEIGHT, 0.05f, "north bound");

        // Block below Bio-Dome GARDEN(960, 360, 360, 200)
        HabitatWorld garden = new HabitatWorld();
        garden.move(0, -1, 1.5f); // drops below GARDEN.y(360)
        garden.move(1, 0, 5f);    // travels east under x ~ 1050
        garden.move(0, 1, 4f);    // pushes upward against GARDEN south face
        near(garden.y(), GARDEN.y() - PLAYER_HEIGHT, 0.05f, "bio-dome garden solid from south");
    }

    private static HabitatWorld nearPanel() {
        HabitatWorld world = new HabitatWorld();
        world.move(1, 0, 1.0f);  // clear east of HAB_AIRLOCK(110..300) & SOLAR_WING(150..370)
        world.move(0, 1, 1.95f); // walk north to corridor beside PANEL(510, 680)
        world.move(1, 0, 0.55f); // approach west edge of PANEL
        world.move(0, 0, 0.45f);
        return world;
    }

    private static HabitatWorld walkToBioDomePerimeter() {
        HabitatWorld world = new HabitatWorld();
        world.move(0, -1, 0.8f); // south below partition
        world.move(1, 0, 3.6f);  // east to x ~ 900..940 approaching Bio-Dome west side
        float step = Math.max(0.05f, (GARDEN.x() - PLAYER_WIDTH - 24f - world.x()) / SPEED);
        world.move(1, 0, step);
        world.move(0, 1, 1.2f);
        return world;
    }

    private static void interactionsFocusAndRoverClick() {
        HabitatWorld world = new HabitatWorld();
        check(world.nearbyFacility() == null, "no remote interaction from spawn");
        world.interact();
        check(world.mode() == Mode.EXPLORING, "cannot interact remotely with E");

        HabitatWorld panel = nearPanel();
        check(panel.nearbyFacility() == Facility.PANEL, "panel prompt available when near");
        panel.interact();
        check(panel.mode() == Mode.INSPECTION, "E near telemetry panel opens INSPECTION");
        float px = panel.x(), py = panel.y();
        panel.move(1, 1, 1f);
        near(panel.x(), px, 0.01f, "inspection freezes X");
        near(panel.y(), py, 0.01f, "inspection freezes Y");
        panel.closePanel();
        panel.move(0, -1, 0.3f);
        check(panel.y() < py, "closing panel restores movement");

        HabitatWorld bio = walkToBioDomePerimeter();
        check(bio.nearbyFacility() == Facility.ROVER, "Bio-Dome Rover facility reachable");
        bio.interact();
        check(bio.mode() == Mode.TERMINAL, "E near Bio-Dome opens unified Rover Terminal");
        bio.closePanel();
        check(bio.mode() == Mode.EXPLORING, "close restores EXPLORING");

        // Direct Rover click hit-test in world coordinates
        Box roverBox = HabitatWorld.roverBayBox(0, 0, 2);
        check(HabitatWorld.isRoverHit(roverBox.centerX(), roverBox.centerY(), 0, 0, 2),
            "clicking center of Rover hits");
        check(!HabitatWorld.isRoverHit(120f, 120f, 0, 0, 2),
            "clicking distant Martian regolith misses Rover");
        world.openRoverTerminal();
        check(world.mode() == Mode.TERMINAL && world.currentSpeed() == 0f,
            "direct Rover click opens TERMINAL and stops movement");
    }

    private static void emotePlaybackAndCharacterHitTest() {
        HabitatWorld world = new HabitatWorld();
        check(Emote.values().length == 4, "exactly 4 emote options available");
        Box playerBox = world.playerBounds();
        check(world.isPlayerHit(playerBox.centerX(), playerBox.centerY()),
            "clicking astronaut center hits character");
        check(!world.isPlayerHit(playerBox.right() + 60f, playerBox.top() + 60f),
            "clicking far outside astronaut misses character");

        // Trigger emote while exploring stops velocity and advances duration until auto-finish
        world.move(1, 0, 0.2f);
        world.playEmote(Emote.CHEER);
        check(world.isEmoting() && world.activeEmote() == Emote.CHEER && world.currentSpeed() == 0f,
            "playing emote sets active emote and stops velocity");
        world.move(0, 0, Emote.CHEER.duration * 0.5f);
        check(world.isEmoting() && world.emoteElapsed() > 0f,
            "emote remains active mid-duration when idle");
        world.move(0, 0, Emote.CHEER.duration);
        check(!world.isEmoting() && world.activeEmote() == null,
            "emote auto-finishes once duration elapses");

        // Moving cancels an active emote immediately
        world.playEmote(Emote.REST);
        check(world.activeEmote() == Emote.REST, "REST emote starts");
        world.move(1, 0, 0.05f);
        check(!world.isEmoting(), "movement input cancels active emote");

        // Opening terminal cancels active emote and blocks starting new emotes
        world.playEmote(Emote.WAVE);
        world.openRoverTerminal();
        check(!world.isEmoting(), "opening terminal cancels active emote");
        world.playEmote(Emote.DIZZY);
        check(!world.isEmoting(), "cannot trigger emote while terminal is open");
    }

    private static void followCameraFramingAndClamping() {
        FollowCamera cam = new FollowCamera();
        HabitatWorld world = new HabitatWorld();
        cam.update(world, 0f, CAMERA_WIDTH, CAMERA_HEIGHT, true);
        float initX = cam.camX(), initY = cam.camY();
        check(initX >= CAMERA_WIDTH * 0.5f && initX <= WIDTH - CAMERA_WIDTH * 0.5f,
            "initial camera clamped horizontally");
        check(initY >= CAMERA_HEIGHT * 0.5f && initY <= HEIGHT - CAMERA_HEIGHT * 0.5f,
            "initial camera clamped vertically");

        // Walk right past deadzone; camera lags smoothly then follows
        world.move(1, 0, 1.5f);
        cam.update(world, 0.05f, CAMERA_WIDTH, CAMERA_HEIGHT, false);
        check(cam.camX() > initX, "follow camera moves smoothly east with player");
        check(cam.camX() < world.x(), "smooth follow does not teleport rigidly past player");

        // Force astronaut to far east edge -> camera must clamp strictly inside map
        world.move(1, 0, 10f);
        cam.update(world, 1f, CAMERA_WIDTH, CAMERA_HEIGHT, true);
        check(cam.camX() <= WIDTH - CAMERA_WIDTH * 0.5f + 0.01f,
            "camera clamps right edge cleanly with zero void");

        // Entering TERMINAL shifts camera focus to frame Bio-Dome on unobstructed right side
        world.openRoverTerminal();
        cam.update(world, 1f, CAMERA_WIDTH, CAMERA_HEIGHT, true);
        float terminalViewLeft = cam.camX() - CAMERA_WIDTH * 0.5f;
        float terminalViewRight = cam.camX() + CAMERA_WIDTH * 0.5f;
        check(GARDEN.x() >= terminalViewLeft && GARDEN.right() <= terminalViewRight,
            "smart terminal framing keeps Bio-Dome GARDEN comfortably inside viewport");
        check(GARDEN.centerX() > cam.camX(),
            "smart terminal framing keeps Bio-Dome in the gap between the windows");
    }

    private static void cameraZoomPanAndReset() {
        for (float[] view : new float[][]{{CAMERA_WIDTH, CAMERA_HEIGHT}, {1067f, 600f}, {960f, 720f}, {2133f, 600f}}) {
            float w = view[0], h = view[1];
            HabitatWorld world = new HabitatWorld();
            FollowCamera cam = new FollowCamera();
            cam.update(world, 0f, w, h, true);
            insideMap(cam, w, h, "initial view");

            cam.zoomAt(-50f, WIDTH * 0.5f, HEIGHT * 0.5f, w, h);
            cam.update(world, 0.1f, w, h, true);
            near(cam.zoom(), Math.min(FollowCamera.MIN_ZOOM, FollowCamera.maxZoom(w, h)), 0.001f, "nearest zoom limited");
            cam.zoomAt(50f, 900f, 500f, w, h);
            cam.update(world, 0.1f, w, h, true);
            near(cam.zoom(), FollowCamera.maxZoom(w, h), 0.001f, "farthest zoom limited");
            insideMap(cam, w, h, "farthest view");
            cam.pan(5000f, -5000f, w, h);
            cam.update(world, 0.1f, w, h, true);
            insideMap(cam, w, h, "extreme pan");
        }

        float w = CAMERA_WIDTH, h = CAMERA_HEIGHT;
        HabitatWorld world = new HabitatWorld();
        FollowCamera cam = new FollowCamera();
        cam.update(world, 0f, w, h, true);
        cam.pan(300f, 100f, w, h);
        cam.update(world, 0.1f, w, h, false);
        float pointX = cam.camX() + 120f, pointY = cam.camY() - 60f;
        float fractionX = (pointX - cam.camX()) / (w * cam.zoom());
        float fractionY = (pointY - cam.camY()) / (h * cam.zoom());
        cam.zoomAt(-2f, pointX, pointY, w, h);
        cam.update(world, 1f / 60f, w, h, false);
        check(cam.zoom() < 1f && cam.zoom() > 0.6f, "zoom moves smoothly");
        near(cam.camX() + fractionX * w * cam.zoom(), pointX, 0.05f, "cursor point stays put while zooming (x)");
        near(cam.camY() + fractionY * h * cam.zoom(), pointY, 0.05f, "cursor point stays put while zooming (y)");
        for (int i = 0; i < 120; i++) cam.update(world, 1f / 60f, w, h, false);
        near(cam.camX() + fractionX * w * cam.zoom(), pointX, 0.05f, "cursor point stays put after zooming");

        float heldX = cam.camX(), heldZoom = cam.zoom();
        for (int i = 0; i < 60; i++) cam.update(world, 1f / 60f, w, h, false);
        near(cam.camX(), heldX, 0.01f, "manual view stays until the player moves");
        cam.followPlayer();
        cam.update(world, 0.1f, w, h, true);
        check(cam.camX() < heldX, "walking returns the view to the astronaut");
        near(cam.zoom(), heldZoom, 0.001f, "walking keeps the zoom");

        cam.pan(200f, 0f, w, h);
        world.openRoverTerminal();
        cam.update(world, 0.1f, w, h, true);
        near(cam.camX(), GARDEN.centerX(), w * 0.1f, "code mode clears the manual pan and frames the Bio-Dome");
        near(cam.zoom(), heldZoom, 0.001f, "code mode keeps the zoom");
        cam.pan(-150f, 0f, w, h);
        cam.resetView();
        cam.update(world, 0.1f, w, h, true);
        near(cam.zoom(), 1f, 0.001f, "reset restores the default zoom");
        near(cam.camX(), GARDEN.centerX(), w * 0.1f, "reset restores the automatic target");

        cam.zoomAt(Float.NaN, 1f, 1f, w, h);
        cam.pan(Float.NaN, Float.POSITIVE_INFINITY, w, h);
        cam.update(world, 0.1f, w, h, true);
        insideMap(cam, w, h, "invalid input ignored");

        FollowCamera resized = new FollowCamera();
        resized.update(world, 0f, 2133f, 600f, true);
        resized.update(world, 0f, w, h, true);
        near(resized.zoom(), 1f, 0.001f, "default zoom returns after a very wide window");
    }

    private static void insideMap(FollowCamera cam, float w, float h, String message) {
        float halfW = w * cam.zoom() * 0.5f, halfH = h * cam.zoom() * 0.5f;
        check(cam.camX() - halfW >= -0.1f && cam.camX() + halfW <= WIDTH + 0.1f
            && cam.camY() - halfH >= -0.1f && cam.camY() + halfH <= HEIGHT + 0.1f,
            message + " stays inside the map at " + w + "x" + h);
    }

    private static void marsJumpPhysics() {
        near(MARS_GRAVITY, 3.71f, 0.001f, "Mars gravity in m/s2");
        float expectedHeight = JUMP_SPEED * JUMP_SPEED / (2f * MARS_GRAVITY) * UNITS_PER_METER;
        float expectedTime = 2f * JUMP_SPEED / MARS_GRAVITY;
        for (int fps : new int[]{30, 60, 144}) {
            HabitatWorld world = new HabitatWorld();
            check(world.jump() && world.isAirborne(), "jump starts from the ground");
            float peak = 0f, time = 0f;
            while (world.isAirborne() && time < 5f) {
                world.move(0, 0, 1f / fps);
                time += 1f / fps;
                peak = Math.max(peak, world.jumpHeight());
            }
            near(peak, expectedHeight, 0.1f, "peak height follows Mars gravity at " + fps + " FPS");
            near(time, expectedTime, 1f / fps + 0.02f, "air time follows Mars gravity at " + fps + " FPS");
            check(world.jumpHeight() == 0f && world.landingCount() == 1, "lands exactly once on the ground");
        }
        HabitatWorld slowFrame = new HabitatWorld();
        slowFrame.jump();
        slowFrame.move(0, 0, 5f);
        check(!slowFrame.isAirborne() && slowFrame.jumpHeight() == 0f, "one long frame still lands safely");
    }

    private static void marsJumpRules() {
        HabitatWorld world = new HabitatWorld();
        float groundX = world.x(), groundY = world.y();
        world.jump();
        world.move(0, 0, 0.4f);
        check(world.x() == groundX && world.y() == groundY, "a standing jump keeps the ground position");
        float height = world.jumpHeight();
        check(!world.jump(), "no second jump in the air");
        world.move(0, 0, 0.01f);
        check(world.jumpHeight() > height, "an air press does not restart the jump");
        Box body = world.playerBounds();
        check(!world.isPlayerHit(body.centerX(), body.centerY()), "emote menu cannot open in the air");
        world.playEmote(Emote.WAVE);
        check(!world.isEmoting(), "emotes wait until landing");
        world.move(0, 0, 2f);
        check(world.landingCount() == 1 && !world.isAirborne(), "an early air press is forgotten");

        // A press just before landing jumps again once; a press while standing needs a new key press.
        HabitatWorld buffered = new HabitatWorld();
        buffered.jump();
        buffered.move(0, 0, 2f * JUMP_SPEED / MARS_GRAVITY - 0.08f);
        check(buffered.isAirborne() && !buffered.jump(), "still just above the ground");
        buffered.move(0, 0, 0.15f);
        check(buffered.isAirborne() && buffered.landingCount() == 1, "late press jumps right after landing");
        buffered.move(0, 0, 3f);
        check(!buffered.isAirborne() && buffered.landingCount() == 2, "late press is used only once");

        HabitatWorld emoting = new HabitatWorld();
        emoting.playEmote(Emote.REST);
        emoting.jump();
        check(!emoting.isEmoting(), "jumping cancels an emote");

        HabitatWorld running = new HabitatWorld();
        running.move(1, 0, 0.6f);
        float speed = running.vx();
        running.jump();
        running.move(0, 0, 0.5f);
        near(running.vx(), speed, 0.5f, "momentum carries through the air");
        running.move(-1, 0, 0.1f);
        check(running.vx() > 0f && running.vx() < speed, "air control is limited");
        running.move(0, 0, 3f);
        check(!running.isAirborne() && running.currentSpeed() == 0f, "normal braking returns after landing");

        // Jumping never passes through a building.
        HabitatWorld wall = nearPanel();
        Box panel = Facility.PANEL.bounds;
        check(wall.y() < panel.top() && wall.y() + PLAYER_HEIGHT > panel.y(), "starts level with the panel wall");
        for (int i = 0; i < 4; i++) {
            check(wall.jump(), "jump toward the wall");
            wall.move(1, 0, 2f);
        }
        near(wall.x() + PLAYER_WIDTH, panel.x(), 0.01f, "jump stops at the building wall");

        HabitatWorld coding = new HabitatWorld();
        coding.jump();
        coding.move(0, 0, 0.3f);
        coding.openRoverTerminal();
        check(!coding.jump(), "no jump while coding");
        coding.move(1, 1, 2f);
        check(!coding.isAirborne() && coding.jumpHeight() == 0f, "opening the editor in the air still lands");

        HabitatWorld keyed = new HabitatWorld();
        HabitatInput input = new HabitatInput(keyed);
        check(input.keyDown(Keys.SPACE) && keyed.isAirborne(), "Space jumps");
        input.update(2f);
        check(!keyed.isAirborne(), "lands again");
        input.keyDown(Keys.SPACE);
        check(!keyed.isAirborne(), "holding Space does not repeat the jump");
        input.keyUp(Keys.SPACE);
        input.keyDown(Keys.SPACE);
        check(keyed.isAirborne(), "a new Space press jumps again");
        input.keyUp(Keys.SPACE);
        input.update(2f);
        keyed.openRoverTerminal();
        check(!input.keyDown(Keys.SPACE) && !keyed.isAirborne(), "Space reaches the editor while coding");
    }

    private static void inputEdges() {
        HabitatWorld world = nearPanel();
        HabitatInput input = new HabitatInput(world);
        input.keyDown(Keys.E);
        check(world.mode() == Mode.INSPECTION, "E edge opens");
        check(input.keyTyped('e'), "opening E does not leak to editor");
        input.keyDown(Keys.ESCAPE);
        check(world.mode() == Mode.EXPLORING, "Esc closes before UI handles key");
        input.keyDown(Keys.E);
        check(world.mode() == Mode.EXPLORING, "held E cannot reopen after Esc");
        input.keyUp(Keys.E);
        input.keyUp(Keys.ESCAPE);
        input.keyDown(Keys.E);
        check(world.mode() == Mode.INSPECTION, "new E press opens again");
        input.keyUp(Keys.E);
        check(!input.keyTyped('e'), "normal editor E remains editable");
    }

    private static void near(float actual, float expected, float eps, String message) {
        check(Math.abs(actual - expected) <= eps, message + ": " + actual + " expected " + expected);
    }

    private static void check(boolean success, String message) {
        if (!success) throw new AssertionError(message);
        passed++;
    }
}
