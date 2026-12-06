package com.marsreboot.runtime;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Every reference solution appears word for word in docs/mars/KUNCI_JAWABAN.md, so the key never drifts. */
public final class AnswerKeyTest {
    public static void main(String[] args) throws Exception {
        String key = Files.readString(Path.of(args[0]), StandardCharsets.UTF_8).replace("\r\n", "\n");
        int count = 0;
        for (PuzzleDefinition puzzle : PuzzleDefinition.values()) {
            String block = "```python\n" + puzzle.reference() + "\n```";
            if (!key.contains(block)) throw new AssertionError(puzzle + " reference missing or different in " + args[0]);
            if (!key.contains("| " + puzzle.code() + " ") || !key.contains(" | " + puzzle.referenceActions() + " | ")) {
                throw new AssertionError(puzzle + " summary row missing");
            }
            count++;
        }
        System.out.println("PASS: " + count + " answer key references match the code.");
    }
}
