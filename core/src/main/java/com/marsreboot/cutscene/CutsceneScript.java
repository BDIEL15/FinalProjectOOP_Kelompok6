package com.marsreboot.cutscene;

import java.util.List;
import java.util.Map;

/** Immutable, validated cutscene data. */
public record CutsceneScript(Map<String, Sprite> sprites, Map<String, String> music, Map<String, String> sounds,
                             List<Shot> shots) {
    /** {@code additive} sprites brighten what is behind them (glows). */
    public record Sprite(String file, int cols, int rows, boolean additive) {}

    public record Shot(String id, float duration, List<CutsceneCue> cues) {}

    public CutsceneScript {
        sprites = Map.copyOf(sprites);
        music = Map.copyOf(music);
        sounds = Map.copyOf(sounds);
        shots = List.copyOf(shots);
    }
}
