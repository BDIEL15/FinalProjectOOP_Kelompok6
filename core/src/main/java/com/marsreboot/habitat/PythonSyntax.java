package com.marsreboot.habitat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Small tolerant tokenizer for editor colors only; it does not validate Python. */
final class PythonSyntax {
    enum Kind { TEXT, KEYWORD, ROBOT, BUILTIN, NUMBER, STRING, COMMENT }

    /** Tokens are contiguous and cover the complete source. */
    record Token(int start, int end, Kind kind) { }

    private static final Set<String> KEYWORDS = Set.of(
        "False", "None", "True", "and", "as", "assert", "async", "await", "break", "class", "continue", "def",
        "del", "elif", "else", "except", "finally", "for", "from", "global", "if", "import", "in", "is", "lambda",
        "nonlocal", "not", "or", "pass", "raise", "return", "try", "while", "with", "yield");
    private static final Set<String> ROBOT = Set.of(
        "move", "harvest", "can_harvest", "get_pos", "water", "needs_water");
    private static final Set<String> BUILTINS = Set.of(
        "abs", "bool", "dict", "enumerate", "float", "int", "len", "list", "max", "min", "print", "range",
        "reversed", "round", "set", "sorted", "str", "sum", "tuple", "zip");

    private PythonSyntax() { }

    static List<Token> tokenize(String source) {
        List<Token> tokens = new ArrayList<>();
        int textStart = 0, i = 0, length = source.length();
        while (i < length) {
            char c = source.charAt(i);
            int end = i;
            Kind kind = Kind.TEXT;
            int quote = quoteAfterPrefix(source, i);
            if (c == '#') {
                end = source.indexOf('\n', i);
                if (end < 0) end = length;
                kind = Kind.COMMENT;
            } else if (quote >= 0) {
                end = stringEnd(source, quote);
                kind = Kind.STRING;
            } else if (isDigit(c) || (c == '.' && i + 1 < length && isDigit(source.charAt(i + 1)))) {
                end = numberEnd(source, i);
                kind = Kind.NUMBER;
            } else if (isNameStart(c)) {
                end = i + 1;
                while (end < length && isNamePart(source.charAt(end))) end++;
                kind = wordKind(source, i, end);
            }
            if (kind == Kind.TEXT) {
                i = Math.max(i + 1, end);
                continue;
            }
            if (textStart < i) tokens.add(new Token(textStart, i, Kind.TEXT));
            tokens.add(new Token(i, end, kind));
            i = textStart = end;
        }
        if (textStart < length) tokens.add(new Token(textStart, length, Kind.TEXT));
        return tokens;
    }

    private static Kind wordKind(String source, int start, int end) {
        String word = source.substring(start, end);
        if (KEYWORDS.contains(word)) return Kind.KEYWORD;
        // An attribute such as robot.move is not the game's global function.
        if (start > 0 && source.charAt(start - 1) == '.') return Kind.TEXT;
        if (ROBOT.contains(word)) return Kind.ROBOT;
        return BUILTINS.contains(word) ? Kind.BUILTIN : Kind.TEXT;
    }

    /** Index of the opening quote, including after prefixes such as r, f or rb; -1 when this is not a string. */
    private static int quoteAfterPrefix(String source, int start) {
        int i = start;
        while (i < source.length() && i - start < 2 && "rRbBfFuUtT".indexOf(source.charAt(i)) >= 0) i++;
        return i < source.length() && (source.charAt(i) == '"' || source.charAt(i) == '\'') ? i : -1;
    }

    private static int stringEnd(String source, int quote) {
        int length = source.length();
        String mark = String.valueOf(source.charAt(quote));
        boolean triple = source.startsWith(mark.repeat(3), quote);
        String close = triple ? mark.repeat(3) : mark;
        int i = quote + close.length();
        while (i < length) {
            if (source.charAt(i) == '\\') {
                i = Math.min(length, i + 2);
            } else if (source.startsWith(close, i)) {
                return i + close.length();
            } else if (!triple && source.charAt(i) == '\n') {
                return i; // Still being typed: keep the next line colored normally.
            } else {
                i++;
            }
        }
        return length;
    }

    private static int numberEnd(String source, int start) {
        int i = start;
        boolean prefixed = source.charAt(i) == '0' && i + 1 < source.length()
            && "xXoObB".indexOf(source.charAt(i + 1)) >= 0;
        while (i < source.length()) {
            char c = source.charAt(i);
            boolean exponentSign = (c == '+' || c == '-') && !prefixed && i > start
                && (source.charAt(i - 1) == 'e' || source.charAt(i - 1) == 'E');
            if (!isNamePart(c) && !exponentSign && (c != '.' || prefixed)) break;
            i++;
        }
        return i;
    }

    private static boolean isDigit(char c) { return c >= '0' && c <= '9'; }
    private static boolean isNameStart(char c) { return c == '_' || Character.isLetter(c); }
    private static boolean isNamePart(char c) { return c == '_' || Character.isLetterOrDigit(c); }
}
