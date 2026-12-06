package com.marsreboot.habitat;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.TextArea;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.UIUtils;
import com.badlogic.gdx.utils.Align;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Editing assistance, syntax colors and replay highlighting on the Scene2D widget; native Undo and clipboard are retained. */
final class PythonCodeArea extends TextArea {
    private static final Map<PythonSyntax.Kind, Color> COLORS = new EnumMap<>(Map.of(
        PythonSyntax.Kind.TEXT, Color.valueOf("F1E9DF"),
        PythonSyntax.Kind.KEYWORD, Color.valueOf("FB923C"),
        PythonSyntax.Kind.ROBOT, Color.valueOf("5EEAD4"),
        PythonSyntax.Kind.BUILTIN, Color.valueOf("93C5FD"),
        PythonSyntax.Kind.NUMBER, Color.valueOf("FDE68A"),
        PythonSyntax.Kind.STRING, Color.valueOf("F9A8D4"),
        PythonSyntax.Kind.COMMENT, Color.valueOf("8B9BB4")));

    /** One row on screen. A wrapped source line has several rows; only the first one shows its number. */
    record Row(int start, int end, float y, int sourceLine, boolean first) { }

    private final LineProbe probe = new LineProbe();
    private final Drawable activeLineBackground;
    private final Color tint = new Color();
    private List<PythonSyntax.Token> tokens = List.of();
    private String tokenizedText = "";
    private int activeLine;

    // Where the caret was before following the replay, and where following last placed it (-1: not moved).
    private int caretBeforeFollow, followCaret = -1;
    private String followText;

    PythonCodeArea(String text,TextFieldStyle style,Drawable activeLineBackground) {
        super(text,style);
        this.activeLineBackground = activeLineBackground;
        setFocusTraversal(false);
        setOnlyFontChars(false);
    }

    int activeLine() { return activeLine; }

    private java.util.function.IntConsumer fontStep;

    /** Ctrl + / - / 0 call this with +1, -1 or 0 (reset) while the editor has the keyboard focus. */
    void setFontStepHandler(java.util.function.IntConsumer handler) { fontStep = handler; }

    /** Lays the text out again after the style's font changed size; text, caret and selection stay. */
    void fontChanged() {
        int anchor = selectionStart, caret = cursor;
        boolean selected = hasSelection;
        setStyle(getStyle());
        updateDisplayText();
        calculateOffsets();
        if (selected) setSelection(anchor, caret);
        else setCursorPosition(caret);
    }

    /** Highlights a 1-based source line and keeps it visible; 0 clears it and gives an untouched caret back. */
    void setActiveLine(int line) {
        if (line == activeLine) return;
        activeLine = line;
        if (line == 0) {
            if (followCaret >= 0 && caretUntouched()) placeCaret(caretBeforeFollow);
            followCaret = -1;
        } else if (visibleRows().stream().noneMatch(row -> row.sourceLine() == line)) {
            int offset = lineStart(line);
            if (offset < 0 || hasSelection) return; // Never discard the player's selection.
            if (followCaret < 0 || !caretUntouched()) {
                caretBeforeFollow = cursor;
                followText = text;
            }
            placeCaret(offset);
            followCaret = offset;
        }
    }

    private boolean caretUntouched() {
        return !hasSelection && cursor == followCaret && text.equals(followText);
    }

    private void placeCaret(int offset) {
        setCursorPosition(offset);
        setSelection(offset, offset);
        clearSelection();
    }

    private int lineStart(int line) {
        int offset = 0;
        for (int i = 1; i < line; i++) {
            offset = text.indexOf('\n', offset) + 1;
            if (offset == 0) return -1;
        }
        return offset;
    }

    /** Rows currently on screen, numbered by source line even when long lines wrap. */
    List<Row> visibleRows() {
        calculateOffsets(); // After setText, TextArea still holds the old text's line breaks until this runs.
        return rowsAt(0f, 0f);
    }

    private List<Row> rowsAt(float x, float y) {
        probe.rows.clear();
        probe.getData().lineHeight = getStyle().font.getLineHeight(); // TextArea spaces rows with this font.
        super.drawText(null, probe, x, y); // The probe records each row instead of drawing it.
        List<Row> rows = new ArrayList<>();
        int counted = 0, line = 1;
        for (float[] row : probe.rows) {
            int start = (int) row[0];
            for (; counted < start; counted++) if (text.charAt(counted) == '\n') line++;
            rows.add(new Row(start, (int) row[1], row[2], line, start == 0 || text.charAt(start - 1) == '\n'));
        }
        // TextArea has no row for the empty line after a final newline.
        if ((rows.isEmpty() || newLineAtEnd()) && rows.size() < getLinesShowing()
            && getFirstLineShowing() + rows.size() < Math.max(1, getLines())) {
            for (; counted < text.length(); counted++) if (text.charAt(counted) == '\n') line++;
            float rowY = rows.isEmpty() ? y : rows.get(rows.size() - 1).y() - getStyle().font.getLineHeight();
            rows.add(new Row(text.length(), text.length(), rowY, line, true));
        }
        return rows;
    }

    @Override protected void drawText(Batch batch, BitmapFont font, float x, float y) {
        if (!text.equals(tokenizedText)) {
            tokens = PythonSyntax.tokenize(text);
            tokenizedText = text;
        }
        List<Row> rows = rowsAt(x, y);
        float alpha = font.getColor().a;
        float lineHeight = font.getLineHeight();
        for (Row row : rows) {
            if (activeLine > 0 && row.sourceLine() == activeLine) {
                batch.setColor(1f, 1f, 1f, alpha);
                activeLineBackground.draw(batch, getX(), row.y() - (lineHeight + textHeight) * 0.5f, getWidth(), lineHeight);
            }
        }
        tint.set(font.getColor());
        int next = 0;
        for (Row row : rows) {
            if (row.start() == row.end()) continue;
            while (next < tokens.size() && tokens.get(next).end() <= row.start()) next++;
            for (int i = next; i < tokens.size() && tokens.get(i).start() < row.end(); i++) {
                PythonSyntax.Token token = tokens.get(i);
                int start = Math.max(row.start(), token.start()), end = Math.min(row.end(), token.end());
                if (start >= end) continue;
                Color color = COLORS.get(token.kind());
                font.setColor(color.r, color.g, color.b, alpha);
                font.draw(batch, displayText, x + glyphPositions.get(start) - glyphPositions.get(row.start()), row.y(),
                    start, end, 0f, Align.left, false);
            }
        }
        font.setColor(tint);
    }

    /** Stand-in font that records the rows TextArea would draw; it owns no texture. */
    private static final class LineProbe extends BitmapFont {
        private final List<float[]> rows = new ArrayList<>();

        LineProbe() { super(new BitmapFontData(), new TextureRegion(), false); }

        @Override public GlyphLayout draw(Batch batch, CharSequence str, float x, float y, int start, int end,
                                          float targetWidth, int halign, boolean wrap) {
            rows.add(new float[]{start, end, y});
            return null;
        }
    }

    @Override protected InputListener createInputListener() {
        return new TextAreaListener() {
            @Override public boolean keyDown(InputEvent event,int keycode) {
                // AltGr arrives as Ctrl+Alt on some Windows layouts; it must not change the font.
                if(fontStep!=null && hasKeyboardFocus() && UIUtils.ctrl() && !UIUtils.alt()) {
                    int direction=CodeFontSize.keyDirection(keycode);
                    if(direction!=CodeFontSize.NONE) { fontStep.accept(direction); return true; }
                }
                return super.keyDown(event,keycode);
            }
            @Override public boolean keyTyped(InputEvent event,char character) {
                // The same keys also type a character; with Ctrl they only change the font.
                if(fontStep!=null && hasKeyboardFocus() && UIUtils.ctrl() && !UIUtils.alt()
                    && (character=='-'||character=='+'||character=='='||character=='0'||character==0x1F)) return true;
                if(isDisabled() || !hasKeyboardFocus())return super.keyTyped(event,character);
                var edit=PythonEditing.edit(text,hasSelection?selectionStart:cursor,cursor,character,UIUtils.shift());
                if(edit==null)return super.keyTyped(event,character);
                if(!edit.text().equals(text)) {
                    int lo=Math.min(hasSelection?selectionStart:cursor,cursor);
                    int hi=Math.max(hasSelection?selectionStart:cursor,cursor);
                    if(character=='\t') {
                        // Indent only each line's whitespace; do not retype the unchanged block.
                        String[] oldLines=text.split("\n",-1),newLines=edit.text().split("\n",-1);
                        int at=text.length();
                        for(int line=oldLines.length-1;line>=0;line--) {
                            at-=oldLines[line].length();
                            if(!oldLines[line].equals(newLines[line])) replaceNative(event,at,oldLines[line],newLines[line]);
                            at--;
                        }
                    } else if(lo!=hi && "([{\"'".indexOf(character)>=0) {
                        replaceNative(event,hi,"",String.valueOf(edit.text().charAt(hi+1)));
                        replaceNative(event,lo,"",String.valueOf(character));
                    } else replaceNative(event,0,text,edit.text());
                }
                // setSelection also updates TextArea's cursor line/scroll state.
                PythonCodeArea.this.setCursorPosition(edit.cursor());
                setSelection(edit.cursor(),edit.cursor());
                selectionStart=edit.anchor();hasSelection=edit.anchor()!=edit.cursor();
                // Native TextArea refreshes scrolling even for a non-printable no-op.
                super.keyTyped(event, '\0');
                return true;
            }
            private void replaceNative(InputEvent event,int offset,String before,String after) {
                int start=0,oldEnd=before.length(),newEnd=after.length();
                while(start<oldEnd && start<newEnd && before.charAt(start)==after.charAt(start))start++;
                while(oldEnd>start && newEnd>start && before.charAt(oldEnd-1)==after.charAt(newEnd-1)){oldEnd--;newEnd--;}
                PythonCodeArea.this.setCursorPosition(offset+start);
                setSelection(offset+start,offset+oldEnd);
                String insertion=after.substring(start,newEnd);
                if(insertion.isEmpty())super.keyTyped(event,'\b');
                else for(int i=0;i<insertion.length();i++)super.keyTyped(event,insertion.charAt(i));
            }
        };
    }
}
