package com.marsreboot;

/**
 * Remembers who has already seen a cutscene: the intro by default, or the ending via
 * {@link #ending}. Each account has its own flag, so an account logging in for the first time sees
 * the intro once; an account that already has progress on the server counts as seen (see
 * {@link MarsRebootGame#recordAccountProgress}). Guests share one device-wide flag, as before
 * accounts had their own.
 */
final class IntroRecord {
    /** Storage for the flags; the game backs it with libGDX Preferences, checks with a map. */
    interface Store {
        boolean get(String key);

        void put(String key);
    }

    static final String GUEST_KEY = "introSeen";
    static final String ENDING_KEY = "endingSeen";

    private final Store store;
    private final String flag;

    IntroRecord(Store store) {
        this(store, GUEST_KEY);
    }

    private IntroRecord(Store store, String flag) {
        this.store = store;
        this.flag = flag;
    }

    /**
     * The record of who has seen the ending cutscene, in the same store. The flag is tied to the
     * number of puzzles, so a game update that adds puzzles shows the ending again at the new finish.
     */
    static IntroRecord ending(Store store, int puzzleCount) {
        return new IntroRecord(store, ENDING_KEY + "." + puzzleCount);
    }

    /** {@code account} is the logged-in username, or null for a guest. */
    static String key(String account) {
        return key(GUEST_KEY, account);
    }

    private static String key(String flag, String account) {
        return account == null ? flag : flag + ".account." + account;
    }

    boolean seen(String account) {
        return store.get(key(flag, account));
    }

    void markSeen(String account) {
        store.put(key(flag, account));
    }
}
