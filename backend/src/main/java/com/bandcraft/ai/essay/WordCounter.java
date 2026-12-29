package com.bandcraft.ai.essay;

import java.util.regex.Pattern;

public final class WordCounter {

    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private WordCounter() {
    }

    public static int countWords(String content) {
        if (content == null) {
            return 0;
        }
        String normalized = content.strip();
        if (normalized.isEmpty()) {
            return 0;
        }
        return WHITESPACE.split(normalized).length;
    }
}
