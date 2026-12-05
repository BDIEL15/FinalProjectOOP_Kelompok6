package com.marsreboot.dialogue;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.marsreboot.dialogue.DialogueScript.Line;
import com.marsreboot.dialogue.DialogueScript.Speaker;
import com.marsreboot.habitat.SoundBank;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Visual-novel dialogue over the habitat. Put it first in the input chain: while dialogue is open it
 * takes all new input, except when {@code suspended} (the exit confirmation is open).
 */
public final class DialogueOverlay extends InputAdapter implements Disposable {
    private static final Color INK = Color.valueOf("0B0F1A");
    private static final Color CYAN = Color.valueOf("22D3EE");
    private static final Color ORANGE = Color.valueOf("F27D2E");
    private static final Color TEXT = Color.valueOf("F8FAFC");
    private static final Color MUTED = Color.valueOf("CBD5E1");
    private static final float MARGIN = 40f;
    private static final float PANEL_Y = 40f;
    private static final float PANEL_HEIGHT = 132f;
    private static final float PADDING = 24f;
    private static final float TEXT_SCALE = 0.6f;
    private static final float LISTENING = 0.42f;

    private final DialoguePlayer player;
    private final BooleanSupplier suspended;
    private final ExtendViewport viewport = new ExtendViewport(960f, 600f);
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final GlyphLayout layout = new GlyphLayout();
    private final Rectangle skipButton = new Rectangle();
    private final Vector2 pointer = new Vector2();
    private final Map<String, Texture> textures = new HashMap<>();
    /** Each speaker keeps their last expression while the other one talks. */
    private final Map<Speaker, String> moods = new EnumMap<>(Speaker.class);
    /** Keys pressed during dialogue stay blocked until released, so they never type into the editor. */
    private final Set<Integer> blockedKeys = new HashSet<>();
    private final BitmapFont font;

    public DialogueOverlay(DialoguePlayer player, BooleanSupplier suspended) {
        this.player = player;
        this.suspended = suspended;
        for (String sheet : new String[] {"portraits", "rover_portraits"}) {
            for (String variant : new String[] {"", "_talk", "_blink"}) load("cutscene/" + sheet + variant);
        }
        load("habitat/mars_rover");
        font = DialogueGraphics.font("ui/ui_sans_bold");
    }

    /** Optional art is skipped when missing. */
    private void load(String name) {
        FileHandle file = DialogueGraphics.resolve(name + ".png");
        if (!file.exists()) return;
        Texture texture = new Texture(file);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures.put(name, texture);
    }

    private boolean takesInput() {
        return player.isActive() && !suspended.getAsBoolean();
    }

    /** Call when the window loses focus, because key releases may be missed. */
    public void releaseKeys() {
        blockedKeys.clear();
    }

    @Override
    public boolean keyDown(int keycode) {
        if (!takesInput()) return false;
        if (blockedKeys.add(keycode)) {
            switch (keycode) {
                case Keys.SPACE, Keys.ENTER, Keys.NUMPAD_ENTER -> player.advance();
                case Keys.ESCAPE -> skip();
                default -> { }
            }
        }
        return true;
    }

    /** Releases always pass through, so keys held before the dialogue opened are let go correctly. */
    @Override
    public boolean keyUp(int keycode) {
        blockedKeys.remove(keycode);
        return false;
    }

    @Override
    public boolean keyTyped(char character) {
        return takesInput() || (!blockedKeys.isEmpty() && !suspended.getAsBoolean());
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointerId, int button) {
        if (!takesInput()) return false;
        viewport.unproject(pointer.set(screenX, screenY));
        if (skipButton.contains(pointer)) skip();
        else player.advance();
        return true;
    }

    @Override
    public boolean mouseMoved(int screenX, int screenY) {
        return takesInput();
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        return takesInput();
    }

    private void skip() {
        SoundBank.play(SoundBank.Sfx.CLICK);
        player.skip();
    }

    public void render(float delta, boolean reducedMotion) {
        if (!takesInput()) return;
        player.update(Math.min(delta, 0.1f));
        Line line = player.line();
        moods.put(line.speaker(), line.mood());

        viewport.apply(true);
        float w = viewport.getWorldWidth();
        float h = viewport.getWorldHeight();
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        fill(INK, 0.72f, 0f, 0f, w, h);
        fill(INK, 0.95f, 0f, 0f, w, PANEL_Y); // keeps the controls readable over the dock
        for (Speaker speaker : Speaker.values()) drawSpeaker(speaker, line, w, reducedMotion);
        drawPanel(line, w);
        drawControls(w);
    }

    private void drawSpeaker(Speaker speaker, Line line, float w, boolean reducedMotion) {
        boolean speaking = speaker == line.speaker();
        boolean talking = speaking && player.isTyping() && !reducedMotion;
        TextureRegion image = portrait(speaker, talking, reducedMotion);
        if (image == null) return;
        // Whole-number scaling keeps the pixels square.
        float scale = image.getRegionWidth() < 80 ? 4f : 3f;
        float width = image.getRegionWidth() * scale;
        float height = image.getRegionHeight() * scale;
        float x = speaker == Speaker.ASTRONAUT ? MARGIN + 16f : w - MARGIN - 16f - width;
        float y = PANEL_Y + PANEL_HEIGHT;
        if (DialogueGraphics.mouthOpen(talking, player.lineTime())) height += 3f;
        float light = speaking ? 1f : LISTENING;
        batch.begin();
        batch.setColor(light, light, light, 1f);
        // The rover art faces right; it stands on the right, so it is mirrored to face the astronaut.
        if (speaker == Speaker.ROVER) batch.draw(image, x + width, y, -width, height);
        else batch.draw(image, x, y, width, height);
        batch.setColor(Color.WHITE);
        batch.end();
    }

    private TextureRegion portrait(Speaker speaker, boolean talking, boolean reducedMotion) {
        boolean astronaut = speaker == Speaker.ASTRONAUT;
        String sheet = astronaut ? "cutscene/portraits" : "cutscene/rover_portraits";
        Texture texture = reducedMotion ? null
            : textures.get(sheet + DialogueGraphics.faceVariant(talking, player.lineTime()));
        if (texture == null) texture = textures.get(sheet);
        if (texture == null) {
            Texture sprite = astronaut ? null : textures.get("habitat/mars_rover");
            return sprite == null ? null : new TextureRegion(sprite);
        }
        int cols = astronaut ? 4 : 2;
        int width = texture.getWidth() / cols;
        int height = texture.getHeight() / 2;
        int cell = Math.max(0, speaker.moodIndex(moods.getOrDefault(speaker, "")));
        return new TextureRegion(texture, cell % cols * width, cell / cols * height, width, height);
    }

    private void drawPanel(Line line, float w) {
        float width = w - 2f * MARGIN;
        Color accent = line.speaker() == Speaker.ASTRONAUT ? CYAN : ORANGE;
        fill(accent, 1f, MARGIN - 2f, PANEL_Y - 2f, width + 4f, PANEL_HEIGHT + 4f);
        fill(INK, 1f, MARGIN, PANEL_Y, width, PANEL_HEIGHT);
        float top = PANEL_Y + PANEL_HEIGHT - 16f;
        write(0.46f, accent, line.speaker().name(), MARGIN + PADDING, top);
        String text = DialogueGraphics.wrap(font, layout, line.text(), TEXT_SCALE, width - 2f * PADDING);
        write(TEXT_SCALE, TEXT, text.substring(0, player.visibleChars()), MARGIN + PADDING, top - 30f);
    }

    private void drawControls(float w) {
        skipButton.set(w - MARGIN - 110f, 0f, 110f + MARGIN, PANEL_Y - 2f);
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        write(0.42f, skipButton.contains(pointer) ? CYAN : MUTED, "[Esc] Lewati", w - MARGIN - 88f, 26f);
        write(0.42f, MUTED, "[Spasi] lanjut", MARGIN, 26f);
    }

    private void fill(Color color, float alpha, float x, float y, float width, float height) {
        Gdx.gl.glEnable(GL20.GL_BLEND); // SpriteBatch.end() turns blending off
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(color.r, color.g, color.b, alpha);
        shapes.rect(x, y, width, height);
        shapes.end();
    }

    private void write(float scale, Color color, String text, float x, float y) {
        batch.begin();
        font.getData().setScale(scale);
        font.setColor(color);
        font.draw(batch, text, x, y);
        batch.end();
    }

    /** Whether the whole current line fits inside the panel; used by desktop checks. */
    public boolean currentLineFits() {
        float width = viewport.getWorldWidth() - 2f * (MARGIN + PADDING);
        layout.setText(font, DialogueGraphics.wrap(font, layout, player.line().text(), TEXT_SCALE, width));
        return layout.width <= width && layout.height <= PANEL_HEIGHT - 46f - 14f;
    }

    public void resize(int width, int height) {
        if (width > 0 && height > 0) viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        shapes.dispose();
        batch.dispose();
        font.dispose();
        textures.values().forEach(Texture::dispose);
    }
}
