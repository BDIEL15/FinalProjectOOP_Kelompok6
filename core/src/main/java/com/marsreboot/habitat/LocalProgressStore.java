package com.marsreboot.habitat;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.marsreboot.runtime.PuzzleDefinition;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Menyimpan progres puzzle selesai dan draf kode Python secara lokal memakai libGDX Preferences.
 * Data dipisahkan per akun login (atau "guest" jika bermain sebagai tamu).
 */
public final class LocalProgressStore {

    private static final String DEFAULT_PREFS = "mars-reboot-progress";

    private final String preferencesName;
    private final boolean enabled;

    public LocalProgressStore() {
        this(DEFAULT_PREFS, true);
    }

    public LocalProgressStore(String preferencesName) {
        this(preferencesName, true);
    }

    private LocalProgressStore(String preferencesName, boolean enabled) {
        this.preferencesName = preferencesName;
        this.enabled = enabled;
    }

    /** Mode nonaktif dipakai oleh tes otomatis agar tidak tercampur dengan save lokal pemain. */
    public static LocalProgressStore disabled() {
        return new LocalProgressStore(DEFAULT_PREFS, false);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Set<PuzzleDefinition> loadCompleted(String username) {
        Preferences prefs = preferences();
        if (prefs == null) {
            return EnumSet.noneOf(PuzzleDefinition.class);
        }
        String raw = prefs.getString(profileKey(username) + "_completed", "");
        return decodeCompleted(raw);
    }

    public void saveCompleted(String username, Set<PuzzleDefinition> completed) {
        Preferences prefs = preferences();
        if (prefs == null) return;
        prefs.putString(profileKey(username) + "_completed", encodeCompleted(completed));
        prefs.flush();
    }

    public Map<PuzzleDefinition, String> loadDrafts(String username) {
        Map<PuzzleDefinition, String> loaded = new EnumMap<>(PuzzleDefinition.class);
        Preferences prefs = preferences();
        if (prefs == null) {
            return loaded;
        }
        String prefix = profileKey(username) + "_draft_";
        for (PuzzleDefinition puzzle : PuzzleDefinition.values()) {
            String key = prefix + puzzle.code();
            if (prefs.contains(key)) {
                loaded.put(puzzle, prefs.getString(key, puzzle.starter()));
            }
        }
        return loaded;
    }

    public void saveDraft(String username, PuzzleDefinition puzzle, String code) {
        Preferences prefs = preferences();
        if (prefs == null || puzzle == null || code == null) return;
        prefs.putString(profileKey(username) + "_draft_" + puzzle.code(), code);
        prefs.flush();
    }

    static String profileKey(String username) {
        if (username == null || username.isBlank()) {
            return "guest";
        }
        return "user_" + username.trim().toLowerCase(Locale.ROOT);
    }

    static String encodeCompleted(Set<PuzzleDefinition> completed) {
        if (completed == null || completed.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (PuzzleDefinition puzzle : PuzzleDefinition.values()) {
            if (completed.contains(puzzle)) {
                if (!out.isEmpty()) out.append(',');
                out.append(puzzle.code());
            }
        }
        return out.toString();
    }

    static Set<PuzzleDefinition> decodeCompleted(String raw) {
        Set<PuzzleDefinition> result = EnumSet.noneOf(PuzzleDefinition.class);
        if (raw == null || raw.isBlank()) {
            return result;
        }
        for (String token : raw.split(",")) {
            String code = token.trim();
            for (PuzzleDefinition puzzle : PuzzleDefinition.values()) {
                if (puzzle.code().equalsIgnoreCase(code)) {
                    result.add(puzzle);
                    break;
                }
            }
        }
        return result;
    }

    private Preferences preferences() {
        if (!enabled || Gdx.app == null) {
            return null;
        }
        return Gdx.app.getPreferences(preferencesName);
    }
}
