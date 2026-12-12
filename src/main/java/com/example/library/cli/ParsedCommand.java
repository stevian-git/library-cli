package com.example.library.cli;

import java.util.Locale;

/**
 * One input line split into a command name and its argument. The argument is the rest of
 * the line, so titles with spaces work with or without surrounding double quotes.
 */
record ParsedCommand(String name, String argument) {

    static ParsedCommand parse(String line) {
        String trimmed = line.strip();
        int split = indexOfWhitespace(trimmed);
        if (split < 0) {
            return new ParsedCommand(trimmed.toLowerCase(Locale.ROOT), "");
        }
        String name = trimmed.substring(0, split).toLowerCase(Locale.ROOT);
        return new ParsedCommand(name, unquote(trimmed.substring(split).strip()));
    }

    private static int indexOfWhitespace(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    private static String unquote(String text) {
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            return text.substring(1, text.length() - 1).strip();
        }
        return text;
    }
}
