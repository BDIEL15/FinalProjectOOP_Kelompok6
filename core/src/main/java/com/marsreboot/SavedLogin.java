package com.marsreboot;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Remembers the last account that logged in successfully on this computer, so Home can fill the
 * name and password in again after the game is closed. "Keluar akun" forgets the password and
 * keeps the name.
 *
 * <p>The password is only Base64-encoded so it is not readable at a glance in the preferences
 * file. That is not encryption: anyone who can open the player's home folder can recover it.
 */
final class SavedLogin {
    /** Storage for the values; the game backs it with libGDX Preferences, checks with a map. */
    interface Store {
        /** The stored value, or {@code ""} when there is none. */
        String get(String key);

        void put(String key, String value);

        void remove(String key);
    }

    /** Name and password to put in the login fields; empty strings when nothing is saved. */
    record Entry(String username, String password) {
    }

    static final String USERNAME_KEY = "login.username";
    static final String PASSWORD_KEY = "login.password";
    private static final String PREFIX = "b64:";

    private final Store store;

    SavedLogin(Store store) {
        this.store = store;
    }

    Entry load() {
        return new Entry(store.get(USERNAME_KEY), decode(store.get(PASSWORD_KEY)));
    }

    /** Called after a login succeeds. */
    void remember(String username, String password) {
        store.put(USERNAME_KEY, username);
        store.put(PASSWORD_KEY, PREFIX + Base64.getEncoder().encodeToString(password.getBytes(StandardCharsets.UTF_8)));
    }

    /** Called on "Keluar akun": the name stays filled in, the password does not. */
    void forgetPassword() {
        store.remove(PASSWORD_KEY);
    }

    private static String decode(String stored) {
        if (!stored.startsWith(PREFIX)) return "";
        try {
            return new String(Base64.getDecoder().decode(stored.substring(PREFIX.length())), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException damaged) {
            return "";
        }
    }
}
