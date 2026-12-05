package com.marsreboot.cutscene;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;
import com.marsreboot.dialogue.DialogueGraphics;
import com.marsreboot.habitat.SoundBank;
import java.util.HashMap;
import java.util.Map;

/**
 * Cutscene music and sounds. Follows the game's mute setting and stays silent when audio is
 * unavailable, so playback never depends on it.
 */
final class CutsceneAudio implements CutsceneAudioOutput, Disposable {
    /** Sound id in the script that is played while text is typed. */
    private static final String BLIP = "blip";
    private static final float MUSIC_VOLUME = 0.5f;
    private static final float SOUND_VOLUME = 0.7f;
    private static final float BLIP_VOLUME = 0.25f;
    private static final float FADE_SECONDS = 1.2f;

    private final Map<String, String> musicFiles;
    private final Map<String, Sound> sounds = new HashMap<>();
    private Music music;
    private float fadeIn;

    CutsceneAudio(CutsceneScript script) {
        musicFiles = script.music();
        if (Gdx.audio == null) return;
        script.sounds().forEach((id, file) -> {
            try {
                sounds.put(id, Gdx.audio.newSound(DialogueGraphics.resolve(file)));
            } catch (RuntimeException e) {
                Gdx.app.error("Cutscene", "Sound unavailable: " + file, e);
            }
        });
    }

    void update(float delta) {
        if (music == null) return;
        fadeIn = Math.min(1f, fadeIn + delta / FADE_SECONDS);
        music.setVolume(SoundBank.isMuted() ? 0f : MUSIC_VOLUME * fadeIn);
    }

    @Override
    public void music(String id) {
        stopMusic();
        String file = musicFiles.get(id);
        if (file == null || Gdx.audio == null) return;
        try {
            music = Gdx.audio.newMusic(DialogueGraphics.resolve(file));
            music.setLooping(true);
            music.setVolume(0f);
            music.play();
            fadeIn = 0f;
        } catch (RuntimeException e) {
            Gdx.app.error("Cutscene", "Music unavailable: " + file, e);
        }
    }

    @Override
    public void sound(String id) {
        play(id, SOUND_VOLUME);
    }

    @Override
    public void blip() {
        play(BLIP, BLIP_VOLUME);
    }

    private void play(String id, float volume) {
        Sound sound = sounds.get(id);
        if (sound != null && !SoundBank.isMuted()) sound.play(volume);
    }

    @Override
    public void stopSounds() {
        sounds.values().forEach(Sound::stop);
    }

    void pause() {
        if (music != null) music.pause();
    }

    void resume() {
        if (music != null) music.play();
    }

    private void stopMusic() {
        if (music == null) return;
        music.stop();
        music.dispose();
        music = null;
    }

    void stop() {
        stopMusic();
        stopSounds();
    }

    @Override
    public void dispose() {
        stop();
        sounds.values().forEach(Sound::dispose);
        sounds.clear();
    }
}
