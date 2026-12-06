package com.marsreboot;

import java.util.HashSet;
import java.util.Set;

/** Dependency-free checks of who sees the intro cutscene (no OpenGL). */
public final class IntroRecordTest {
    private static int count;

    public static void main(String[] args) {
        Set<String> saved = new HashSet<>();
        IntroRecord record = new IntroRecord(new IntroRecord.Store() {
            @Override
            public boolean get(String key) {
                return saved.contains(key);
            }

            @Override
            public void put(String key) {
                saved.add(key);
            }
        });

        check(!record.seen(null), "a new guest sees the intro");
        check(!record.seen("ayu"), "a new account sees the intro");

        record.markSeen(null);
        check(record.seen(null), "a guest who watched it skips it next time");
        check(!record.seen("ayu"), "an account logging in for the first time still sees it after a guest watched");

        record.markSeen("ayu");
        check(record.seen("ayu"), "an account that watched it skips it next time");
        check(!record.seen("budi"), "another account on the same device still sees it");

        check(IntroRecord.key(null).equals("introSeen"), "guests keep the old flag, so existing players are not shown it again");
        check(!IntroRecord.key("introSeen").equals(IntroRecord.key(null)), "an account named like the flag cannot clash with guests");

        IntroRecord ending = IntroRecord.ending(new IntroRecord.Store() {
            @Override
            public boolean get(String key) {
                return saved.contains(key);
            }

            @Override
            public void put(String key) {
                saved.add(key);
            }
        }, 9);
        check(!ending.seen(null) && !ending.seen("ayu"), "watching the intro does not count as watching the ending");
        ending.markSeen("ayu");
        check(ending.seen("ayu"), "an account that watched the ending is not shown it again automatically");
        check(!ending.seen(null) && !ending.seen("budi"), "the ending flag is per account, like the intro");
        check(record.seen("ayu") && !record.seen("budi"), "the ending flag leaves the intro flags alone");
        IntroRecord longer = IntroRecord.ending(new IntroRecord.Store() {
            @Override
            public boolean get(String key) {
                return saved.contains(key);
            }

            @Override
            public void put(String key) {
                saved.add(key);
            }
        }, 13);
        check(!longer.seen("ayu"), "an ending watched for 9 puzzles is shown again when the game has 13");
        System.out.println("PASS: " + count + " intro record checks.");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        count++;
    }
}
