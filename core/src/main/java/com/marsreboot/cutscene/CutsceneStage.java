package com.marsreboot.cutscene;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g3d.decals.CameraGroupStrategy;
import com.badlogic.gdx.graphics.g3d.decals.Decal;
import com.badlogic.gdx.graphics.g3d.decals.DecalBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.marsreboot.dialogue.DialogueGraphics;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws flat sprites as decals at different depths in a 3D scene. Scripts use 960x600 screen units; each
 * sprite is scaled by its depth, so depth changes parallax but not its size at the resting camera.
 */
final class CutsceneStage implements Disposable {
    /** Camera distance at which one world unit equals one screen unit on the focus plane. */
    private static final float FOCUS = 724f;
    private static final int MAX_DUST = 240;
    private static final int MAX_EXHAUST = 130;
    private static final Color DUST_NEAR = Color.valueOf("F2A04E");
    private static final Color DUST_FAR = Color.valueOf("8F3A2C");
    private static final Color FLAME = Color.valueOf("FFE9A8");
    private static final Color FIRE = Color.valueOf("F27D2E");
    private static final Color SMOKE = Color.valueOf("8A5A50");

    private final PerspectiveCamera camera = new PerspectiveCamera();
    private final DecalBatch batch;
    private final Map<String, TextureRegion[]> regions = new HashMap<>();
    private final Map<String, CutsceneScript.Sprite> sprites;
    private final List<Texture> textures = new ArrayList<>();
    private final TextureRegion pixel;
    private final List<Decal> pool = new ArrayList<>();
    private final Color color = new Color();
    private int used;

    CutsceneStage(CutsceneScript script) {
        sprites = script.sprites();
        script.sprites().forEach((id, sprite) -> regions.put(id, load(sprite)));
        Pixmap white = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        white.setColor(Color.WHITE);
        white.fill();
        Texture texture = new Texture(white);
        white.dispose();
        textures.add(texture);
        pixel = new TextureRegion(texture);
        camera.near = 10f;
        camera.far = FOCUS * 12f;
        // Back to front; equal depths keep script order because the sort is stable. No depth test, so
        // transparent edges never hide other sprites and 16-bit depth precision does not matter.
        batch = new DecalBatch(new CameraGroupStrategy(camera, (a, b) -> Float.compare(a.getZ(), b.getZ())) {
            @Override
            public void beforeGroups() {
                super.beforeGroups();
                Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
            }
        });
    }

    private TextureRegion[] load(CutsceneScript.Sprite sprite) {
        Texture texture = new Texture(DialogueGraphics.resolve(sprite.file()));
        Texture.TextureFilter filter = sprite.additive() ? Texture.TextureFilter.Linear : Texture.TextureFilter.Nearest;
        texture.setFilter(filter, filter);
        textures.add(texture);
        int width = texture.getWidth() / sprite.cols();
        int height = texture.getHeight() / sprite.rows();
        TextureRegion[] frames = new TextureRegion[sprite.cols() * sprite.rows()];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = new TextureRegion(texture, i % sprite.cols() * width, i / sprite.cols() * height, width, height);
        }
        return frames;
    }

    /** Frame of a sprite sheet, or null when the script has no such sprite. */
    TextureRegion region(String sprite, int frame) {
        TextureRegion[] frames = regions.get(sprite);
        return frames == null || frame >= frames.length ? null : frames[frame];
    }

    void render(CutsceneFrame frame, float worldWidth, float worldHeight) {
        camera.viewportWidth = worldWidth;
        camera.viewportHeight = worldHeight;
        camera.fieldOfView = 2f * MathUtils.atan2(worldHeight / 2f, FOCUS) * MathUtils.radiansToDegrees;
        float shakeX = MathUtils.sin(frame.time * 47f) * frame.shake * 7f;
        float shakeY = MathUtils.sin(frame.time * 61f + 1f) * frame.shake * 5f;
        camera.position.set(frame.cameraX + shakeX, frame.cameraY + shakeY, FOCUS - frame.cameraZ);
        camera.direction.set(0f, 0f, -1f);
        camera.up.set(0f, 1f, 0f);
        camera.update();

        used = 0;
        for (CutsceneFrame.SpriteState s : frame.sprites) {
            Color.rgba8888ToColor(color, s.tint);
            color.a *= s.alpha;
            Decal decal = add(regions.get(s.sprite)[s.frame], s.x, s.y, s.depth,
                s.flipX ? -s.width : s.width, s.height, color);
            decal.setRotationZ(s.rotation);
            if (sprites.get(s.sprite).additive()) decal.setBlending(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        }
        for (CutsceneFrame.Emitter emitter : frame.emitters) {
            if (emitter.kind() == EffectCue.Kind.DUST) dust(emitter, frame.reducedMotion);
            else exhaust(emitter, frame.reducedMotion);
        }
        batch.flush();
    }

    /** Wind-blown streaks travelling right, spread over many depths for strong parallax. */
    private void dust(CutsceneFrame.Emitter e, boolean reducedMotion) {
        int amount = (int) (MAX_DUST * MathUtils.clamp(e.strength(), 0f, 1f) * (reducedMotion ? 0.35f : 1f));
        float speedScale = reducedMotion ? 0.12f : 1f;
        for (int i = 0; i < amount; i++) {
            float depth = 0.55f + noise(i, 1) * 1.6f;
            float speed = (240f + 520f * noise(i, 2)) * speedScale / depth;
            float x = (noise(i, 3) * 1500f + e.time() * speed) % 1500f - 750f;
            float y = noise(i, 4) * 720f - 360f + MathUtils.sin(e.time() * speedScale * 2f + i) * 8f;
            float size = 3f + 4f * noise(i, 5);
            color.set(DUST_FAR).lerp(DUST_NEAR, noise(i, 6));
            color.a = 0.25f + 0.45f * noise(i, 7);
            add(pixel, x, y, depth, size * (2f + 5f * e.strength()), size, color);
        }
    }

    /** Engine flame that cools into smoke below the emitter position. */
    private void exhaust(CutsceneFrame.Emitter e, boolean reducedMotion) {
        int amount = (int) (MAX_EXHAUST * MathUtils.clamp(e.strength(), 0f, 1f));
        for (int i = 0; i < amount; i++) {
            float offset = noise(i, 1);
            float age = reducedMotion ? offset : (e.time() * 1.1f + offset) % 1f;
            float x = e.x() + (noise(i, 2) - 0.5f) * (22f + 90f * age);
            float y = e.y() - age * 170f;
            float size = 9f + 20f * age;
            color.set(FLAME).lerp(FIRE, Math.min(1f, age * 3f)).lerp(SMOKE, Math.max(0f, age * 1.5f - 0.5f));
            color.a = Math.min(1f, 1.8f * (1f - age));
            add(pixel, x, y, e.depth(), size, size, color);
        }
    }

    /** Repeatable pseudo-random number in [0, 1). */
    private static float noise(int index, int channel) {
        int hash = index * 0x9E3779B1 + channel * 0x85EBCA6B;
        hash = (hash ^ hash >>> 15) * 0x2C1B3C6D;
        hash = (hash ^ hash >>> 12) * 0x297A2D39;
        return ((hash ^ hash >>> 15) & 0xFFFFFF) / (float) 0x1000000;
    }

    private Decal add(TextureRegion region, float x, float y, float depth, float width, float height, Color tint) {
        if (used == pool.size()) pool.add(Decal.newDecal(region, true));
        Decal decal = pool.get(used++);
        decal.setTextureRegion(region);
        decal.setBlending(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        decal.setRotationZ(0f);
        decal.setDimensions(width * depth, height * depth);
        decal.setPosition(x * depth, y * depth, FOCUS * (1f - depth));
        decal.setColor(tint);
        batch.add(decal);
        return decal;
    }

    @Override
    public void dispose() {
        batch.dispose();
        textures.forEach(Texture::dispose);
    }
}
