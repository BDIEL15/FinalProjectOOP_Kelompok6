package com.marsreboot.dialogue;

import com.marsreboot.dialogue.DialogueScript.Line;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** Types one line at a time and waits for the player. Conversations queue up. Contains no OpenGL code. */
public final class DialoguePlayer {
    public static final int CHARS_PER_SECOND = 40;
    private static final int CHARS_PER_BLIP = 3;

    private final Deque<List<Line>> conversations = new ArrayDeque<>();
    private final Runnable blip;
    private int lineIndex;
    private float time;
    private boolean revealed;

    /** @param blip called while text is being typed */
    public DialoguePlayer(Runnable blip) {
        this.blip = blip;
    }

    public void play(List<Line> conversation) {
        if (!conversation.isEmpty()) conversations.addLast(conversation);
    }

    public boolean isActive() {
        return !conversations.isEmpty();
    }

    /** The current line, or null when idle. */
    public Line line() {
        return isActive() ? conversations.getFirst().get(lineIndex) : null;
    }

    /** Seconds since the current line appeared. */
    public float lineTime() {
        return time;
    }

    public int visibleChars() {
        if (!isActive()) return 0;
        int length = line().text().length();
        return revealed ? length : Math.min(length, (int) (time * CHARS_PER_SECOND));
    }

    public boolean isTyping() {
        return isActive() && visibleChars() < line().text().length();
    }

    public void update(float delta) {
        if (!isActive()) return;
        int before = visibleChars();
        time += Math.max(0f, delta);
        if (visibleChars() / CHARS_PER_BLIP > before / CHARS_PER_BLIP) blip.run();
    }

    /** Completes the text being typed, or moves on to the next line. */
    public void advance() {
        if (!isActive()) return;
        if (isTyping()) {
            revealed = true;
        } else if (lineIndex + 1 < conversations.getFirst().size()) {
            startLine(lineIndex + 1);
        } else {
            skip();
        }
    }

    /** Ends the current conversation; the next one in the queue starts. */
    public void skip() {
        conversations.pollFirst();
        startLine(0);
    }

    private void startLine(int index) {
        lineIndex = index;
        time = 0f;
        revealed = false;
    }
}
