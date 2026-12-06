package com.marsreboot;

import java.util.HashMap;
import java.util.Map;

/** Dependency-free checks of the remembered login (no OpenGL, no server). */
public final class SavedLoginTest {
    private static int count;

    public static void main(String[] args) {
        Map<String, String> saved = new HashMap<>();
        SavedLogin login = new SavedLogin(new SavedLogin.Store() {
            @Override
            public String get(String key) {
                return saved.getOrDefault(key, "");
            }

            @Override
            public void put(String key, String value) {
                saved.put(key, value);
            }

            @Override
            public void remove(String key) {
                saved.remove(key);
            }
        });

        check(login.load().equals(new SavedLogin.Entry("", "")), "nothing filled in before the first login");

        login.remember("ayu", "sandi rahasia 123!");
        check(login.load().equals(new SavedLogin.Entry("ayu", "sandi rahasia 123!")), "after a login, name and password come back after a restart");
        check(!saved.get(SavedLogin.PASSWORD_KEY).contains("sandi"), "the password is not stored as plain text");

        login.remember("budi", "kata-sandi-baru");
        check(login.load().equals(new SavedLogin.Entry("budi", "kata-sandi-baru")), "the latest successful login replaces the old one");

        login.forgetPassword();
        check(login.load().equals(new SavedLogin.Entry("budi", "")), "Keluar akun keeps the name and forgets the password");

        saved.put(SavedLogin.PASSWORD_KEY, "b64:###");
        check(login.load().password().isEmpty(), "a damaged value gives an empty password instead of a crash");
        saved.put(SavedLogin.PASSWORD_KEY, "plain");
        check(login.load().password().isEmpty(), "an unknown format is ignored");
        System.out.println("PASS: " + count + " saved login checks.");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        count++;
    }
}
