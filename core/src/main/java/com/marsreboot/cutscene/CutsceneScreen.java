package com.marsreboot.cutscene;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.marsreboot.dialogue.DialogueGraphics;
import com.marsreboot.habitat.HabitatUi;
import com.marsreboot.habitat.SoundBank;

/**
 * Plays a cutscene: the 3D stage plus a 2D overlay for subtitles, portraits and text. Presentation only.
 * Space, Enter or a click continues; Esc or the skip button ends it. {@code onFinished} runs once.
 */
public final class CutsceneScreen extends ScreenAdapter {
    /** Only this speaker's portrait moves its mouth. */
    private static final String PLAYER_SPEAKER = "ASTRONAUT";
    private static final Color INK = Color.valueOf("0B0F1A");
    private static final Color CYAN = Color.valueOf("22D3EE");
    private static final Color ORANGE = Color.valueOf("F27D2E");
    private static final Color TEXT = Color.valueOf("F8FAFC");
    private static final Color MUTED = Color.valueOf("CBD5E1");
    private static final Color PORTRAIT_BACK = Color.valueOf("35253A");
    private static final float BAR = 34f;
    private static final float MARGIN = 40f;
    private static final float PANEL_Y = 44f;
    private static final float PANEL_HEIGHT = 112f;
    private static final float PORTRAIT = 148f;

    // Wider or narrower windows get black bars, so backgrounds never run out at the edges.
    private final ExtendViewport viewport = new ExtendViewport(960f, 600f, 1100f, 680f);
    private final CutsceneStage stage;
    private final CutsceneAudio audio;
    private final CutsceneTimeline timeline;
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final GlyphLayout layout = new GlyphLayout();
    private final BitmapFont sans;
    private final BitmapFont mono;
    private final Rectangle skipButton = new Rectangle();
    private final Vector2 pointer = new Vector2();

    public CutsceneScreen(String scriptPath, Runnable onFinished) {
        // Validate the script before creating GL resources, so a bad script leaks nothing.
        CutsceneScript script = CutsceneLoader.parse(DialogueGraphics.resolve(scriptPath).readString("UTF-8"),
            path -> DialogueGraphics.resolve(path).exists());
        stage = new CutsceneStage(script);
        audio = new CutsceneAudio(script);
        // Deferred because the owner disposes this screen, which must not happen during render().
        timeline = new CutsceneTimeline(script, audio, () -> Gdx.app.postRunnable(onFinished));
        sans = DialogueGraphics.font("ui/ui_sans_bold");
        mono = DialogueGraphics.font("ui/ui_mono");
    }

    public CutsceneTimeline timeline() {
        return timeline;
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                switch (keycode) {
                    case Keys.SPACE, Keys.ENTER, Keys.NUMPAD_ENTER -> timeline.advance();
                    case Keys.ESCAPE -> skip();
                    default -> { return false; }
                }
                return true;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointerId, int button) {
                viewport.unproject(pointer.set(screenX, screenY));
                if (skipButton.contains(pointer)) skip();
                else timeline.advance();
                return true;
            }
        });
    }

    private void skip() {
        if (timeline.isFinished()) return;
        SoundBank.play(SoundBank.Sfx.CLICK);
        timeline.skipAll();
    }

    @Override
    public void render(float delta) {
        float step = Math.min(delta, 0.1f);
        timeline.update(step);
        audio.update(step);
        draw(timeline.sample(HabitatUi.isReducedMotion()));
    }

    private void draw(CutsceneFrame frame) {
        ScreenUtils.clear(Color.BLACK, true);
        viewport.apply(true);
        float w = viewport.getWorldWidth();
        float h = viewport.getWorldHeight();
        stage.render(frame, w, h);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        batch.setProjectionMatrix(viewport.getCamera().combined);

        fill(Color.WHITE, frame.flash * 0.55f, 0f, 0f, w, h);
        drawTexts(frame, w, h);
        fill(Color.BLACK, frame.fade, 0f, 0f, w, h);
        fill(Color.BLACK, 1f, 0f, 0f, w, BAR);
        fill(Color.BLACK, 1f, 0f, h - BAR, w, BAR);
        drawDialogue(frame, w);
        drawControls(w, h);
    }

    private void fill(Color color, float alpha, float x, float y, float width, float height) {
        if (alpha <= 0f) return;
        Gdx.gl.glEnable(GL20.GL_BLEND); // SpriteBatch.end() turns blending off
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(color.r, color.g, color.b, Math.min(1f, alpha));
        shapes.rect(x, y, width, height);
        shapes.end();
    }

    private void drawTexts(CutsceneFrame frame, float w, float h) {
        for (CutsceneFrame.Text text : frame.texts) {
            String shown = text.text().substring(0, text.visibleChars());
            float y = h / 2f + text.y();
            switch (text.style()) {
                case CAPTION -> write(sans, 0.5f, MUTED, text.alpha(), shown, MARGIN, h - BAR - 26f);
                case ALERT -> {
                    fill(INK, 0.8f * text.alpha(), 0f, y - 36f, w, 52f);
                    writeCentered(sans, 0.7f, ORANGE, text, w, y);
                }
                case TITLE -> writeCentered(sans, 1.35f, TEXT, text, w, y);
                case TERMINAL -> {
                    boolean cursor = frame.reducedMotion || frame.time % 1f < 0.5f;
                    write(mono, 0.62f, CYAN, text.alpha(), shown + (cursor ? "_" : ""), w / 2f - 290f, y);
                }
            }
        }
    }

    private void writeCentered(BitmapFont font, float scale, Color color, CutsceneFrame.Text text, float w, float y) {
        font.getData().setScale(scale);
        layout.setText(font, text.text());
        write(font, scale, color, text.alpha(), text.text().substring(0, text.visibleChars()),
            (w - layout.width) / 2f, y);
    }

    private void write(BitmapFont font, float scale, Color color, float alpha, String text, float x, float y) {
        batch.begin();
        font.getData().setScale(scale);
        font.setColor(color.r, color.g, color.b, alpha);
        font.draw(batch, text, x, y);
        batch.end();
    }

    private void drawDialogue(CutsceneFrame frame, float w) {
        CutsceneFrame.Subtitle subtitle = frame.subtitle;
        CutsceneFrame.Portrait portrait = frame.portrait;
        float left = MARGIN;
        if (subtitle != null) {
            fill(CYAN, 0.9f, left - 2f, PANEL_Y - 2f, w - 2f * MARGIN + 4f, PANEL_HEIGHT + 4f);
            fill(INK, 1f, left, PANEL_Y, w - 2f * MARGIN, PANEL_HEIGHT);
        }
        if (portrait != null) {
            TextureRegion face = face(portrait, subtitle, frame.reducedMotion);
            float portraitHeight = PORTRAIT * face.getRegionHeight() / face.getRegionWidth();
            boolean lifted = !frame.reducedMotion && DialogueGraphics.mouthOpen(isTalking(subtitle), portrait.time());
            fill(CYAN, portrait.alpha(), left - 2f, PANEL_Y - 2f, PORTRAIT + 4f, portraitHeight + 4f);
            fill(PORTRAIT_BACK, portrait.alpha(), left, PANEL_Y, PORTRAIT, portraitHeight);
            batch.begin();
            batch.setColor(1f, 1f, 1f, portrait.alpha());
            batch.draw(face, left, PANEL_Y, PORTRAIT, portraitHeight + (lifted ? 3f : 0f));
            batch.setColor(Color.WHITE);
            batch.end();
            left += PORTRAIT + 4f;
        }
        if (subtitle == null) return;
        float textX = left + 20f;
        float top = PANEL_Y + PANEL_HEIGHT - 16f;
        if (!subtitle.speaker().isEmpty()) {
            write(sans, 0.42f, subtitle.speaker().equals(PLAYER_SPEAKER) ? CYAN : ORANGE, 1f,
                subtitle.speaker(), textX, top);
            top -= 26f;
        }
        String text = DialogueGraphics.wrap(sans, layout, subtitle.text(), 0.56f, w - MARGIN - 20f - textX);
        write(sans, 0.56f, TEXT, 1f, text.substring(0, subtitle.visibleChars()), textX, top);
    }

    private static boolean isTalking(CutsceneFrame.Subtitle subtitle) {
        return subtitle != null && subtitle.speaker().equals(PLAYER_SPEAKER)
            && subtitle.visibleChars() < subtitle.text().length();
    }

    /** Uses the optional "_talk" and "_blink" versions of a portrait sheet when the script has them. */
    private TextureRegion face(CutsceneFrame.Portrait portrait, CutsceneFrame.Subtitle subtitle, boolean still) {
        TextureRegion neutral = stage.region(portrait.sprite(), portrait.expression());
        if (still) return neutral;
        String variant = DialogueGraphics.faceVariant(isTalking(subtitle), portrait.time());
        TextureRegion face = stage.region(portrait.sprite() + variant, portrait.expression());
        return face == null ? neutral : face;
    }

    private void drawControls(float w, float h) {
        skipButton.set(w - 138f, h - BAR, 138f, BAR);
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        boolean hover = skipButton.contains(pointer);
        write(sans, 0.4f, MUTED, 0.8f, "[Spasi] lanjut", MARGIN, 23f);
        write(sans, 0.4f, hover ? CYAN : MUTED, 1f, "[Esc] Lewati", w - 122f, h - 11f);
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) viewport.update(width, height, true);
    }

    @Override
    public void pause() {
        audio.pause();
    }

    @Override
    public void resume() {
        audio.resume();
    }

    @Override
    public void hide() {
        if (Gdx.input != null) Gdx.input.setInputProcessor(null);
        audio.stop();
    }

    @Override
    public void dispose() {
        audio.dispose();
        stage.dispose();
        shapes.dispose();
        batch.dispose();
        sans.dispose();
        mono.dispose();
    }
}
