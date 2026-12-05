package com.marsreboot.cutscene;

/** Where the timeline sends audio events; tests record them, the game plays them. */
public interface CutsceneAudioOutput {
    /** Switches music; "none" stops it. */
    void music(String id);

    void sound(String id);

    /** Short tick while subtitle text is being typed. */
    void blip();

    void stopSounds();
}
