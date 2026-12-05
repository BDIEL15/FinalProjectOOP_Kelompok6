package com.marsreboot.dialogue;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Text and portrait helpers shared by the cutscene and puzzle dialogue. */
public final class DialogueGraphics {
    private DialogueGraphics() {}

    /** Finds an asset whether the game runs from the assets folder, the project root or a JAR. */
    public static FileHandle resolve(String path) {
        FileHandle handle = Gdx.files.internal(path);
        return handle.exists() ? handle : Gdx.files.local("assets/" + path);
    }

    /** Loads a bitmap font that owns its texture; {@code path} has no extension. */
    public static BitmapFont font(String path) {
        Texture texture = new Texture(resolve(path + ".png"), true);
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        BitmapFont font = new BitmapFont(resolve(path + ".fnt"), new TextureRegion(texture), false);
        font.setOwnsTexture(true);
        font.setUseIntegerPositions(false);
        return font;
    }

    /**
     * Wraps the whole text up front so words do not jump while typing. Only swaps spaces for line
     * breaks, so character positions stay the same.
     */
    public static String wrap(BitmapFont font, GlyphLayout layout, String text, float scale, float width) {
        font.getData().setScale(scale);
        StringBuilder result = new StringBuilder(text);
        int lineStart = 0;
        int lastSpace = -1;
        for (int i = 0; i <= text.length(); i++) {
            if (i < text.length() && text.charAt(i) != ' ') continue;
            layout.setText(font, text.substring(lineStart, i));
            if (layout.width > width && lastSpace > lineStart) {
                result.setCharAt(lastSpace, '\n');
                lineStart = lastSpace + 1;
            }
            lastSpace = i;
        }
        return result.toString();
    }

    /** Whether a talking portrait is in the open-mouth half of its cycle. */
    public static boolean mouthOpen(boolean talking, float time) {
        return talking && time % 0.24f < 0.12f;
    }

    /** Suffix of the portrait sheet to show now: "_talk", "_blink" or "" for the normal sheet. */
    public static String faceVariant(boolean talking, float time) {
        if (mouthOpen(talking, time)) return "_talk";
        return time % 3.1f > 2.95f ? "_blink" : "";
    }
}
