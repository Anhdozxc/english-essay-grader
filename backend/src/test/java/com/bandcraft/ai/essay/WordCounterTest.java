package com.bandcraft.ai.essay;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WordCounterTest {

    @Test
    @DisplayName("Returns 0 for null, empty, or whitespace-only text")
    void shouldReturnZeroForBlankContent() {
        assertThat(WordCounter.countWords(null)).isZero();
        assertThat(WordCounter.countWords("")).isZero();
        assertThat(WordCounter.countWords("   \t\n\r  ")).isZero();
    }

    @ParameterizedTest
    @CsvSource({
            "'Single', 1",
            "'Two words', 2",
            "'   Leading and   multiple    spaces   ', 4",
            "'Paragraph one.\n\nParagraph two has five words.', 7",
            "'Hyphenated well-known state-of-the-art collocations', 4"
    })
    @DisplayName("Counts words accurately across spaces, tabs, newlines, and hyphenated tokens")
    void shouldCountWordsAccurately(String input, int expectedCount) {
        assertThat(WordCounter.countWords(input)).isEqualTo(expectedCount);
    }
}
