package com.marsreboot;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.marsreboot.habitat.HabitatUi;
import com.marsreboot.habitat.SoundBank;
import java.util.ArrayList;
import java.util.List;

/**
 * Title screen: layered Mars landscape with a camera descent, outpost lights, the trailer logo,
 * typed story and a Mulai/Keluar menu. In-game Keluar buttons come back here; only this screen
 * closes the game from its menu. Timing lives in {@link TitleSequence}; this class only draws and
 * routes input. Works without the title art (falls back to the cutscene and habitat sprites).
 */
public final class TitleScreen extends ScreenAdapter implements ExitConfirmationHost {
    static final int MENU_START = 0;
    static final int MENU_QUIT = 1;
    private static final String[] MENU = {"MULAI", "KELUAR"};

    private static final Color NIGHT = Color.valueOf("0B0F18");
    private static final Color CYAN = Color.valueOf("22D3EE");
    private static final Color AMBER = Color.valueOf("F2B45A");
    private static final Color MARS = Color.valueOf("CB795B");
    private static final Color TEXT = Color.valueOf("F1F5F9");
    private static final Color MUTED = Color.valueOf("A9B6C8");
    private static final Color DANGER = Color.valueOf("B91C1C");
    private static final Color PANEL = Color.valueOf("0E1526");
    private static final Color EDGE = Color.valueOf("33415A");

    // Column layout. The logo image's letters span these fractions of its height (from the bottom).
    private static final float LOGO_TEXT_BOTTOM = 0.24f;
    private static final float LOGO_TEXT_TOP = 0.74f;
    private static final float STORY_LINE = 28f;
    private static final float STORY_GAP = 38f;
    private static final float BOX_H = 52f;
    private static final float BOX_GAP = 14f;
    private static final float CHAMFER = 6f;
    private static final float MUSIC_VOLUME = 0.42f;

    /** One parallax layer. {@code baseY} is the bottom edge as a fraction of the view height. */
    private record Layer(Texture texture, float depth, float baseY, boolean cover) {}

    private enum Pending { START, QUIT }

    private final Runnable onStart;
    private final Runnable onQuit;
    private final TitleSequence sequence;
    private final boolean reducedMotion;
    private final ExtendViewport viewport = new ExtendViewport(960f, 600f);
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final GlyphLayout layout = new GlyphLayout();
    private final List<Texture> owned = new ArrayList<>();
    private final List<Layer> layers = new ArrayList<>();
    private final float[][] stars = new float[90][3];
    private final float[][] dust = new float[44][4];
    private final Rectangle[] menuHits = {new Rectangle(), new Rectangle()};
    private final Rectangle[] confirmHits = {new Rectangle(), new Rectangle()};
    private final Vector2 pointer = new Vector2();

    private final BitmapFont titleFont;
    private final BitmapFont monoFont;
    private final Music music;
    private Texture logo;
    private Texture lights;
    private Texture airlock;
    private Texture astronaut;
    private Texture rover;
    private Texture glow;
    private boolean titleArt;

    private int selected = MENU_START;
    private boolean confirmOpen;
    private int confirmSelected;
    private Pending pending;
    private boolean fired;
    private float mouseX;
    private int typedBefore;
    private float logoVisibleTop;
    private float storyFirstY;
    private float menuTop;

    /** First launch: full intro. */
    public TitleScreen(Runnable onStart, Runnable onQuit) {
        this(onStart, onQuit, false);
    }

    /** {@code returning}: back from the game, so skip the intro and show the menu at once. */
    public TitleScreen(Runnable onStart, Runnable onQuit, boolean returning) {
        this.onStart = onStart;
        this.onQuit = onQuit;
        HabitatUi.loadSettings();
        reducedMotion = HabitatUi.isReducedMotion();
        sequence = new TitleSequence(returning, reducedMotion);

        java.util.Random rnd = new java.util.Random(7L);
        for (float[] s : stars) {
            s[0] = rnd.nextFloat();
            s[1] = rnd.nextFloat();
            s[2] = rnd.nextFloat() * MathUtils.PI2;
        }
        for (float[] d : dust) {
            d[0] = rnd.nextFloat();
            d[1] = rnd.nextFloat();
            d[2] = 14f + rnd.nextFloat() * 30f; // speed
            d[3] = rnd.nextFloat() * MathUtils.PI2;
        }

        titleFont = font("ui/ui_sans_bold");
        monoFont = font("ui/ui_mono");
        loadArt();
        music = loadMusic("audio/title/music_title.wav");
    }

    /** Background music; null when audio or the file is missing, so the screen still runs silent. */
    private static Music loadMusic(String path) {
        if (Gdx.audio == null) return null;
        try {
            FileHandle file = resolve(path);
            if (!file.exists()) return null;
            Music m = Gdx.audio.newMusic(file);
            m.setLooping(true);
            m.setVolume(0f);
            return m;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Follows the screen's fades: rises with the intro fade-in, falls with the fade out on leaving. */
    private void updateMusic() {
        if (music == null) return;
        float volume = SoundBank.isMuted() ? 0f : MUSIC_VOLUME * (1f - sequence.blackAlpha());
        music.setVolume(volume);
    }

    // ------------------------------------------------------------------ assets

    private void loadArt() {
        Texture sky = texture("title/sky.png", true);
        titleArt = sky != null;
        if (titleArt) {
            layers.add(new Layer(sky, 0.12f, 0f, true));
            addLayer("title/mountains.png", 0.32f, 0f);
            addLayer("title/dunes.png", 0.58f, 0f);
            addLayer("title/foreground.png", 1f, 0f);
            lights = texture("title/foreground_lights.png", true);
            astronaut = texture("title/astronaut_sit.png", true);
        } else {
            // Until the title art exists: the intro cutscene's backdrop and the habitat sprites.
            Texture fallbackSky = texture("cutscene/sky.png", true);
            if (fallbackSky != null) layers.add(new Layer(fallbackSky, 0.12f, 0f, true));
            addLayer("cutscene/mountains.png", 0.32f, 0.22f);
            addLayer("cutscene/dunes.png", 0.58f, -0.20f);
            airlock = texture("habitat/hab_airlock.png", true);
            astronaut = texture("habitat/astronaut_eva.png", true);
        }
        rover = texture("habitat/mars_rover.png", true);
        glow = texture("habitat/light_glow.png", false);
        logo = texture("title/logo.png", false);
    }

    private void addLayer(String path, float depth, float baseY) {
        Texture tex = texture(path, true);
        if (tex != null) layers.add(new Layer(tex, depth, baseY, false));
    }

    private Texture texture(String path, boolean pixel) {
        FileHandle file = resolve(path);
        if (!file.exists()) return null;
        Texture tex = new Texture(file, !pixel);
        if (pixel) tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        else tex.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        owned.add(tex);
        return tex;
    }

    private BitmapFont font(String base) {
        FileHandle fnt = resolve(base + ".fnt");
        FileHandle png = resolve(base + ".png");
        if (!fnt.exists() || !png.exists()) return new BitmapFont();
        Texture tex = new Texture(png, true);
        tex.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        owned.add(tex);
        BitmapFont f = new BitmapFont(fnt, new TextureRegion(tex), false);
        f.setUseIntegerPositions(false);
        return f;
    }

    private static FileHandle resolve(String path) {
        FileHandle handle = Gdx.files.internal(path);
        return handle.exists() ? handle : Gdx.files.local("assets/" + path);
    }

    // ------------------------------------------------------------------ state, for checks

    TitleSequence sequence() { return sequence; }

    int selectedItem() { return selected; }

    boolean isConfirmOpen() { return confirmOpen; }

    // ------------------------------------------------------------------ actions

    private void activate(int item) {
        if (pending != null) return;
        SoundBank.play(SoundBank.Sfx.CLICK);
        if (item == MENU_START) {
            pending = Pending.START;
            sequence.leave();
        } else {
            openConfirm();
        }
    }

    private void openConfirm() {
        sequence.skipToMenu();
        confirmOpen = true;
        confirmSelected = 0;
    }

    private void confirm(boolean quit) {
        SoundBank.play(SoundBank.Sfx.CLICK);
        confirmOpen = false;
        if (quit && pending == null) {
            pending = Pending.QUIT;
            sequence.leave();
        }
    }

    /** Window X / Alt+F4 on the title screen. */
    @Override
    public void showExitConfirmation() {
        if (pending == null) openConfirm();
    }

    private void moveSelection(int step) {
        int next = MathUtils.clamp(selected + step, 0, MENU.length - 1);
        if (next != selected) {
            selected = next;
            SoundBank.play(SoundBank.Sfx.BLIP);
        }
    }

    @Override
    public void show() {
        if (music != null) {
            updateMusic();
            music.play();
        }
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (pending != null) return true;
                boolean enter = keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER
                        || keycode == Input.Keys.SPACE;
                if (confirmOpen) {
                    switch (keycode) {
                        case Input.Keys.LEFT, Input.Keys.A, Input.Keys.UP, Input.Keys.W -> confirmSelected = 0;
                        case Input.Keys.RIGHT, Input.Keys.D, Input.Keys.DOWN, Input.Keys.S -> confirmSelected = 1;
                        case Input.Keys.TAB -> confirmSelected = 1 - confirmSelected;
                        case Input.Keys.ESCAPE -> confirm(false);
                        default -> {
                            if (!enter) return false;
                            confirm(confirmSelected == 1);
                        }
                    }
                    return true;
                }
                if (!sequence.menuReady()) {
                    if (enter || keycode == Input.Keys.ESCAPE) {
                        sequence.skipToMenu();
                        return true;
                    }
                    return false;
                }
                switch (keycode) {
                    case Input.Keys.UP, Input.Keys.W -> moveSelection(-1);
                    case Input.Keys.DOWN, Input.Keys.S, Input.Keys.TAB -> moveSelection(1);
                    case Input.Keys.ESCAPE -> openConfirm();
                    default -> {
                        if (!enter) return false;
                        activate(selected);
                    }
                }
                return true;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int ptr, int button) {
                if (pending != null) return true;
                viewport.unproject(pointer.set(screenX, screenY));
                if (confirmOpen) {
                    for (int i = 0; i < confirmHits.length; i++) {
                        if (confirmHits[i].contains(pointer)) {
                            confirm(i == 1);
                            break;
                        }
                    }
                    return true;
                }
                if (!sequence.menuReady()) {
                    sequence.skipToMenu();
                    return true;
                }
                for (int i = 0; i < menuHits.length; i++) {
                    if (menuHits[i].contains(pointer)) {
                        selected = i;
                        activate(i);
                        break;
                    }
                }
                return true;
            }

            @Override
            public boolean mouseMoved(int screenX, int screenY) {
                viewport.unproject(pointer.set(screenX, screenY));
                if (confirmOpen) {
                    for (int i = 0; i < confirmHits.length; i++) {
                        if (confirmHits[i].contains(pointer)) confirmSelected = i;
                    }
                } else if (sequence.menuReady() && pending == null) {
                    for (int i = 0; i < menuHits.length; i++) {
                        if (menuHits[i].contains(pointer) && selected != i) {
                            selected = i;
                            SoundBank.play(SoundBank.Sfx.BLIP);
                        }
                    }
                }
                return false;
            }
        });
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(float delta) {
        sequence.update(delta);
        float time = sequence.time();
        if (!reducedMotion && Gdx.input != null && Gdx.graphics.getWidth() > 0) {
            float target = Gdx.input.getX() / (float) Gdx.graphics.getWidth() - 0.5f;
            mouseX += (target - mouseX) * Math.min(1f, delta * 3f);
        }
        playTypingBlips();
        updateMusic();

        viewport.apply(true);
        float w = viewport.getWorldWidth();
        float h = viewport.getWorldHeight();
        float descent = (1f - sequence.cameraRest()) * h * 0.75f;
        ScreenUtils.clear(NIGHT);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        batch.setProjectionMatrix(viewport.getCamera().combined);

        batch.begin();
        if (!layers.isEmpty()) drawLayer(layers.get(0), w, h, descent);
        batch.end();
        drawStars(w, h, time, descent);
        batch.begin();
        for (int i = 1; i < layers.size(); i++) drawLayer(layers.get(i), w, h, descent);
        drawOutpostAndCrew(w, h, time, descent);
        batch.end();
        drawDust(w, h, time, descent);
        drawShade(w, h);

        layoutColumn(w, h);
        batch.begin();
        drawLogo(w);
        drawStory(w, storyFirstY, time);
        drawMenu(w, h, time);
        batch.end();

        if (confirmOpen) drawConfirm(w, h);
        drawBlack(w, h);

        if (pending != null && !fired && sequence.isLeaveDone()) {
            fired = true;
            if (pending == Pending.START) onStart.run();
            else onQuit.run();
        }
    }

    private void playTypingBlips() {
        int typed = 0;
        for (int i = 0; i < TitleSequence.STORY.length; i++) typed += sequence.typedChars(i);
        if (sequence.cursorLine() >= 0 && typed / 3 > typedBefore / 3) SoundBank.play(SoundBank.Sfx.BLIP);
        typedBefore = typed;
    }

    /** SpriteBatch.end() switches blending off, so every shape pass turns it back on. */
    private void beginShapes() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
    }

    private float parallax(float depth) {
        return reducedMotion ? 0f : -mouseX * 26f * depth;
    }

    private void drawLayer(Layer layer, float w, float h, float descent) {
        Texture tex = layer.texture();
        float drawW = w * 1.06f;
        float drawH = tex.getHeight() * drawW / tex.getWidth();
        if (layer.cover() && drawH < h * 1.02f) {
            drawH = h * 1.02f;
            drawW = tex.getWidth() * drawH / tex.getHeight();
        }
        float x = (w - drawW) * 0.5f + parallax(layer.depth());
        float y = layer.baseY() * h - descent * layer.depth();
        batch.draw(tex, x, y, drawW, drawH);
    }

    private void drawStars(float w, float h, float time, float descent) {
        beginShapes();
        float drift = descent * 0.1f;
        for (float[] s : stars) {
            float twinkle = reducedMotion ? 0.8f : 0.35f + 0.65f * (0.5f + 0.5f * MathUtils.sin(time * 1.7f + s[2]));
            float x = s[0] * w + parallax(0.06f);
            float y = h * 0.62f + s[1] * h * 1.1f - drift;
            if (y < h * 0.55f || y > h) continue;
            boolean big = s[2] > 5.6f;
            shapes.setColor(1f, 1f, 1f, twinkle * (big ? 1f : 0.7f));
            shapes.rect(x, y, big ? 3f : 2f, big ? 3f : 2f);
        }
        // A shooting star every 7 s, starting somewhere else each time.
        if (!reducedMotion && sequence.cameraRest() > 0.95f) {
            float period = 7f;
            int n = (int) (time / period);
            float t = time - n * period - 1.5f;
            if (t > 0f && t < 0.75f) {
                float sx = w * (0.25f + 0.5f * frac(n * 0.6180339f));
                float sy = h * (0.78f + 0.15f * frac(n * 0.4142135f));
                float k = t / 0.75f;
                float hx = sx - k * 220f;
                float hy = sy - k * 95f;
                float a = k < 0.2f ? k / 0.2f : 1f - (k - 0.2f) / 0.8f;
                for (int i = 0; i < 10; i++) {
                    shapes.setColor(0.85f, 0.95f, 1f, a * (1f - i / 10f));
                    shapes.rect(hx + i * 6f, hy + i * 2.6f, 3f, 2f);
                }
            }
        }
        shapes.end();
    }

    private void drawOutpostAndCrew(float w, float h, float time, float descent) {
        float lit = sequence.lights();
        float pulse = 0.88f + 0.12f * MathUtils.sin(time * 2.1f);
        float fgX = parallax(1f);

        if (lights != null && lit > 0f && layers.size() > 1) {
            Layer fg = layers.get(layers.size() - 1);
            float drawW = w * 1.06f;
            float drawH = lights.getHeight() * drawW / lights.getWidth();
            float x = (w - drawW) * 0.5f + fgX;
            float y = fg.baseY() * h - descent;
            batch.setColor(1f, 1f, 1f, lit);
            batch.draw(lights, x, y, drawW, drawH);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            batch.setColor(1f, 1f, 1f, lit * 0.45f * pulse);
            batch.draw(lights, x, y, drawW, drawH);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            batch.setColor(Color.WHITE);
        }
        if (airlock != null) {
            float aw = airlock.getWidth() * 0.8f;
            float ah = airlock.getHeight() * 0.8f;
            float ax = w * 0.62f + fgX;
            float ay = 18f - descent;
            batch.draw(airlock, ax, ay, aw, ah);
            drawGlow(ax + aw * 0.5f, ay + ah * 0.45f, 260f, CYAN, lit * 0.55f * pulse);
        }

        float groundY = (titleArt ? h * 0.17f : 34f) - descent;
        if (astronaut != null) {
            float ah = 112f;
            // A two-pose sheet (title art) is twice as wide as it is tall.
            int frames = titleArt && astronaut.getWidth() >= astronaut.getHeight() * 1.6f ? 2 : 1;
            float frameW = astronaut.getWidth() / (float) frames;
            float aw = frameW * ah / astronaut.getHeight();
            // Idle: look up at the sky for a moment every 6 s.
            int frame = frames == 2 && !reducedMotion && (time % 6f) > 4.6f ? 1 : 0;
            float ax = w * 0.16f + fgX;
            batch.draw(astronaut, ax, groundY, aw, ah,
                    (int) (frame * frameW), 0, (int) frameW, astronaut.getHeight(), false, false);
        }
        if (rover != null) {
            float rh = 96f;
            float rw = rover.getWidth() * rh / rover.getHeight();
            float bob = reducedMotion ? 0f : MathUtils.sin(time * 2.4f) * 1.6f;
            float rx = w * 0.16f + 104f + fgX;
            float ry = groundY - 4f + bob;
            batch.draw(rover, rx, ry, rw, rh);
            float blink = reducedMotion ? 0.7f : ((time % 1.2f) < 0.6f ? 1f : 0.25f);
            drawGlow(rx + rw * 0.36f, ry + rh * 0.95f, 46f, CYAN, blink * Math.max(0.3f, lit));
        }
    }

    private void drawGlow(float cx, float cy, float size, Color color, float alpha) {
        if (glow == null || alpha <= 0.01f) return;
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.setColor(color.r, color.g, color.b, alpha);
        batch.draw(glow, cx - size * 0.5f, cy - size * 0.5f, size, size);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(Color.WHITE);
    }

    private void drawDust(float w, float h, float time, float descent) {
        if (reducedMotion) return;
        beginShapes();
        float span = w + 40f;
        for (float[] d : dust) {
            float x = ((d[0] * span + time * d[2]) % span) - 20f + parallax(1.2f);
            float y = d[1] * h * 0.42f + MathUtils.sin(time * 0.9f + d[3]) * 7f - descent * 1.1f;
            float a = 0.18f + 0.22f * (0.5f + 0.5f * MathUtils.sin(time * 1.3f + d[3]));
            shapes.setColor(AMBER.r, AMBER.g, AMBER.b, a);
            shapes.rect(x, y, 2f, 2f);
        }
        shapes.end();
    }

    /** Darkens the sky behind the logo and story so the text stays readable over any art. */
    private void drawShade(float w, float h) {
        beginShapes();
        Color top = new Color(0.02f, 0.03f, 0.07f, 0.62f);
        Color clear = new Color(0.02f, 0.03f, 0.07f, 0f);
        shapes.rect(0f, h * 0.45f, w, h * 0.55f, clear, clear, top, top);
        Color bottom = new Color(0.02f, 0.02f, 0.04f, 0.45f);
        shapes.rect(0f, 0f, w, h * 0.22f, bottom, bottom, clear, clear);
        shapes.end();
    }

    /**
     * Places logo, story and menu as one column, centred a little above the middle and kept clear
     * of the crew at the bottom. The story's space is reserved from the start so nothing jumps
     * while it types; returning players (no story) get a shorter column that sits lower.
     */
    private void layoutColumn(float w, float h) {
        float visible = logo == null ? 56f
                : logoWidth(w) * logo.getHeight() / logo.getWidth() * (LOGO_TEXT_TOP - LOGO_TEXT_BOTTOM);
        float story = sequence.returning() ? 0f : 14f + (TitleSequence.STORY.length - 1) * STORY_LINE;
        float menu = MENU.length * BOX_H + (MENU.length - 1) * BOX_GAP;
        float gapMenu = sequence.returning() ? 46f : 36f;
        float total = visible + (story > 0f ? STORY_GAP + story : 0f) + gapMenu + menu;
        float center = MathUtils.clamp(h * 0.53f, h * 0.24f + total * 0.5f, h * 0.88f - total * 0.5f);
        logoVisibleTop = center + total * 0.5f;
        float visibleBottom = logoVisibleTop - visible;
        storyFirstY = visibleBottom - STORY_GAP;
        float columnBottom = story > 0f ? storyFirstY - story : visibleBottom;
        menuTop = columnBottom - gapMenu;
    }

    private static float logoWidth(float w) {
        return Math.min(w * 0.62f, 640f);
    }

    /** Draws the logo (revealed left to right) with its visible text starting at {@link #logoVisibleTop}. */
    private void drawLogo(float w) {
        float reveal = sequence.logoReveal();
        float flare = sequence.logoFlare();
        if (logo == null) {
            titleFont.getData().setScale(1.05f);
            String name = "mars_reboot.py";
            int n = Math.round(name.length() * reveal);
            layout.setText(titleFont, name);
            float x = w * 0.5f - layout.width * 0.5f;
            titleFont.setColor(CYAN);
            if (n > 0) titleFont.draw(batch, name.substring(0, n), x, logoVisibleTop);
            titleFont.setColor(Color.WHITE);
            titleFont.getData().setScale(1f);
            return;
        }
        float baseW = logoWidth(w);
        float baseH = baseW * logo.getHeight() / logo.getWidth();
        // The image keeps a glow margin; its letters span LOGO_TEXT_BOTTOM..LOGO_TEXT_TOP of its height.
        float centerY = logoVisibleTop - baseH * (LOGO_TEXT_TOP - (LOGO_TEXT_TOP + LOGO_TEXT_BOTTOM) * 0.5f);
        float lw = baseW * (1f + flare * 0.035f);
        float lh = lw * logo.getHeight() / logo.getWidth();
        float lx = w * 0.5f - lw * 0.5f;
        float ly = centerY - lh * (LOGO_TEXT_TOP + LOGO_TEXT_BOTTOM) * 0.5f;
        if (reveal > 0f) {
            int srcW = Math.round(logo.getWidth() * reveal);
            batch.draw(logo, lx, ly, lw * reveal, lh, 0, 0, srcW, logo.getHeight(), false, false);
            if (flare > 0f) {
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                batch.setColor(1f, 1f, 1f, flare * 0.7f);
                batch.draw(logo, lx, ly, lw, lh, 0, 0, logo.getWidth(), logo.getHeight(), false, false);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
                batch.setColor(Color.WHITE);
                drawGlow(w * 0.5f, ly + lh * 0.6f, lw * 1.1f, CYAN, flare * 0.35f);
            }
        }
        if (reveal > 0f && reveal < 1f) {
            // The typing cursor rides the reveal edge, like the trailer's typed title.
            batch.end();
            beginShapes();
            shapes.setColor(CYAN);
            shapes.rect(lx + lw * reveal, ly + lh * 0.38f, lw * 0.022f, lh * 0.33f);
            shapes.end();
            batch.begin();
        }
    }

    private void drawStory(float w, float topY, float time) {
        if (sequence.returning()) return;
        monoFont.getData().setScale(0.5f);
        float widest = 0f;
        for (String line : TitleSequence.STORY) {
            layout.setText(monoFont, "> " + line);
            widest = Math.max(widest, layout.width);
        }
        layout.setText(monoFont, "> ");
        float indent = layout.width;
        float x = w * 0.5f - widest * 0.5f;
        int cursor = sequence.cursorLine();
        boolean blinkOn = (time % 0.8f) < 0.45f;
        for (int i = 0; i < TitleSequence.STORY.length; i++) {
            int n = sequence.typedChars(i);
            if (n == 0 && cursor != i) continue;
            float ly = topY - i * STORY_LINE;
            monoFont.setColor(AMBER);
            monoFont.draw(batch, ">", x, ly);
            String shown = TitleSequence.STORY[i].substring(0, n);
            monoFont.setColor(0f, 0f, 0f, 0.6f);
            monoFont.draw(batch, shown, x + indent + 1.5f, ly - 1.5f);
            monoFont.setColor(i == TitleSequence.STORY.length - 1 ? TEXT : MUTED);
            monoFont.draw(batch, shown, x + indent, ly);
            if (cursor == i && blinkOn) {
                layout.setText(monoFont, shown);
                monoFont.setColor(CYAN);
                monoFont.draw(batch, "_", x + indent + layout.width, ly);
            }
        }
        monoFont.setColor(Color.WHITE);
        monoFont.getData().setScale(1f);
    }

    private void drawMenu(float w, float h, float time) {
        if (!sequence.menuReady()) {
            if (time > 1.2f) {
                monoFont.getData().setScale(0.4f);
                monoFont.setColor(MUTED.r, MUTED.g, MUTED.b, 0.55f + 0.25f * MathUtils.sin(time * 3f));
                drawCentered(monoFont, "[Enter] lewati", w * 0.5f, 34f);
                monoFont.setColor(Color.WHITE);
                monoFont.getData().setScale(1f);
            }
            for (Rectangle r : menuHits) r.set(0f, 0f, 0f, 0f);
            return;
        }
        float in = sequence.menuIn();
        float bw = MathUtils.clamp(w * 0.28f, 240f, 300f);
        float bx = w * 0.5f - bw * 0.5f;
        float[] alpha = new float[MENU.length];
        for (int i = 0; i < MENU.length; i++) {
            alpha[i] = MathUtils.clamp(in * 1.4f - i * 0.25f, 0f, 1f);
            float y = menuTop - BOX_H - i * (BOX_H + BOX_GAP) - (1f - alpha[i]) * 18f;
            if (pending == Pending.START && i == selected) y -= 2f; // pressed
            menuHits[i].set(bx, y, bw, BOX_H);
            if (i == selected) {
                float pulse = 0.75f + 0.25f * MathUtils.sin(time * 4f);
                drawGlow(w * 0.5f, y + BOX_H * 0.5f, bw * 1.15f, accent(i), 0.2f * pulse * alpha[i]);
            }
        }
        batch.end();
        beginShapes();
        for (int i = 0; i < MENU.length; i++) drawMenuBox(menuHits[i], i == selected, accent(i), alpha[i]);
        shapes.end();
        batch.begin();

        titleFont.getData().setScale(0.6f);
        for (int i = 0; i < MENU.length; i++) {
            Rectangle r = menuHits[i];
            boolean on = i == selected;
            layout.setText(titleFont, MENU[i]);
            float tx = r.x + r.width * 0.5f - layout.width * 0.5f;
            float ty = r.y + r.height * 0.5f + layout.height * 0.5f;
            titleFont.setColor(0f, 0f, 0f, 0.7f * alpha[i]);
            titleFont.draw(batch, MENU[i], tx + 2f, ty - 2f);
            Color c = on ? TEXT : MUTED;
            titleFont.setColor(c.r, c.g, c.b, alpha[i]);
            titleFont.draw(batch, MENU[i], tx, ty);
            if (on) {
                float nudge = reducedMotion ? 0f : MathUtils.sin(time * 5f) * 3f;
                titleFont.setColor(AMBER.r, AMBER.g, AMBER.b, alpha[i]);
                titleFont.draw(batch, ">", r.x + 20f + nudge, ty);
            }
        }
        titleFont.setColor(Color.WHITE);
        titleFont.getData().setScale(1f);

        monoFont.getData().setScale(0.36f);
        monoFont.setColor(MUTED.r, MUTED.g, MUTED.b, 0.7f * in);
        drawCentered(monoFont, "Atas/Bawah pilih   Enter konfirmasi   Esc keluar", w * 0.5f, 30f);
        monoFont.setColor(Color.WHITE);
        monoFont.getData().setScale(1f);
    }

    private static Color accent(int item) {
        return item == MENU_QUIT ? MARS : CYAN;
    }

    /**
     * A pixel-art terminal button: drop shadow, chamfered edge, dark inset body, a lit top line,
     * a shaded bottom lip and corner rivets. Selected boxes take the accent colour on the edge.
     */
    private void drawMenuBox(Rectangle r, boolean on, Color accent, float a) {
        if (a <= 0f) return;
        float c = CHAMFER;
        shapes.setColor(0f, 0f, 0f, 0.45f * a);
        chamfered(r.x + 3f, r.y - 4f, r.width, r.height, c);
        Color edge = on ? accent : EDGE;
        shapes.setColor(edge.r, edge.g, edge.b, a);
        chamfered(r.x, r.y, r.width, r.height, c);
        shapes.setColor(0.03f, 0.05f, 0.10f, a);
        chamfered(r.x + 3f, r.y + 3f, r.width - 6f, r.height - 6f, c - 2f);
        Color body = on ? Color.valueOf("1B2A44") : PANEL;
        shapes.setColor(body.r, body.g, body.b, a);
        chamfered(r.x + 5f, r.y + 5f, r.width - 10f, r.height - 10f, c - 3f);
        shapes.setColor(edge.r, edge.g, edge.b, (on ? 0.55f : 0.3f) * a);
        shapes.rect(r.x + 9f, r.y + r.height - 9f, r.width - 18f, 2f);
        shapes.setColor(0f, 0f, 0f, 0.35f * a);
        shapes.rect(r.x + 5f, r.y + 5f, r.width - 10f, 5f);
        Color rivet = on ? AMBER : EDGE;
        shapes.setColor(rivet.r, rivet.g, rivet.b, a);
        float rv = 3f;
        shapes.rect(r.x + 9f, r.y + 9f, rv, rv);
        shapes.rect(r.x + r.width - 9f - rv, r.y + 9f, rv, rv);
        shapes.rect(r.x + 9f, r.y + r.height - 9f - rv - 3f, rv, rv);
        shapes.rect(r.x + r.width - 9f - rv, r.y + r.height - 9f - rv - 3f, rv, rv);
    }

    /** Rectangle with stepped (pixel) corners cut by {@code c}. */
    private void chamfered(float x, float y, float w, float h, float c) {
        float half = c * 0.5f;
        shapes.rect(x + c, y, w - 2f * c, h);
        shapes.rect(x, y + c, w, h - 2f * c);
        shapes.rect(x + half, y + half, w - c, h - c);
    }

    private void drawConfirm(float w, float h) {
        beginShapes();
        shapes.setColor(0.01f, 0.02f, 0.05f, 0.68f);
        shapes.rect(0f, 0f, w, h);
        float pw = 460f;
        float ph = 190f;
        float px = w * 0.5f - pw * 0.5f;
        float py = h * 0.5f - ph * 0.5f;
        shapes.setColor(Color.valueOf("070B14"));
        shapes.rect(px - 3f, py - 3f, pw + 6f, ph + 6f);
        shapes.setColor(CYAN);
        shapes.rect(px - 1f, py - 1f, pw + 2f, ph + 2f);
        shapes.setColor(PANEL);
        shapes.rect(px + 1f, py + 1f, pw - 2f, ph - 2f);
        shapes.setColor(AMBER);
        shapes.rect(px - 1f, py + ph - 3f, 14f, 4f);
        shapes.rect(px + pw - 13f, py - 1f, 14f, 4f);

        float bw = 170f;
        float bh = 42f;
        float by = py + 22f;
        for (int i = 0; i < 2; i++) {
            float bx = w * 0.5f + (i == 0 ? -bw - 10f : 10f);
            confirmHits[i].set(bx, by, bw, bh);
            boolean on = confirmSelected == i;
            Color edge = on ? (i == 1 ? Color.valueOf("FCA5A5") : CYAN) : Color.valueOf("33415A");
            Color fill = i == 1 ? (on ? DANGER : Color.valueOf("7F1D1D")) : (on ? Color.valueOf("2E4263") : Color.valueOf("1B283D"));
            shapes.setColor(edge);
            shapes.rect(bx - 2f, by - 2f, bw + 4f, bh + 4f);
            shapes.setColor(fill);
            shapes.rect(bx, by, bw, bh);
        }
        shapes.end();

        batch.begin();
        titleFont.getData().setScale(0.52f);
        titleFont.setColor(CYAN);
        drawCentered(titleFont, "KELUAR DARI GAME?", w * 0.5f, py + ph - 26f);
        monoFont.getData().setScale(0.42f);
        monoFont.setColor(MUTED);
        drawCentered(monoFont, "Skor dan kode yang tersimpan tetap aman.", w * 0.5f, py + ph - 78f);
        titleFont.getData().setScale(0.44f);
        String[] labels = {"Batal", "Keluar"};
        for (int i = 0; i < 2; i++) {
            Rectangle r = confirmHits[i];
            titleFont.setColor(TEXT);
            drawCentered(titleFont, labels[i], r.x + r.width * 0.5f, r.y + r.height * 0.5f + 9f);
        }
        titleFont.setColor(Color.WHITE);
        monoFont.setColor(Color.WHITE);
        titleFont.getData().setScale(1f);
        monoFont.getData().setScale(1f);
        batch.end();
    }

    private void drawBlack(float w, float h) {
        float a = sequence.blackAlpha();
        if (a <= 0f) return;
        beginShapes();
        shapes.setColor(0f, 0f, 0f, a);
        shapes.rect(0f, 0f, w, h);
        shapes.end();
    }

    private void drawCentered(BitmapFont font, String text, float cx, float y) {
        layout.setText(font, text);
        font.draw(batch, text, cx - layout.width * 0.5f, y);
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) viewport.update(width, height, true);
    }

    @Override
    public void hide() {
        if (Gdx.input != null) Gdx.input.setInputProcessor(null);
        if (music != null) music.stop();
    }

    @Override
    public void dispose() {
        if (music != null) music.dispose();
        shapes.dispose();
        batch.dispose();
        titleFont.dispose();
        monoFont.dispose();
        for (Texture tex : owned) tex.dispose();
    }
}
