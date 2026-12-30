package com.bandcraft.ai.grading;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class BandScoreCalculatorTest {

    @ParameterizedTest(name = "IELTS ({0}, {1}, {2}, {3}) -> overall {4}")
    @CsvSource({
            "6.0, 6.0, 6.0, 6.0, 6.0",
            "6.0, 6.0, 6.0, 6.5, 6.0",
            "6.0, 6.5, 6.0, 6.5, 6.5",
            "6.5, 6.5, 6.5, 6.0, 6.5",
            "6.5, 6.5, 6.5, 6.5, 6.5",
            "6.5, 6.5, 6.5, 7.0, 6.5",
            "7.0, 7.0, 6.5, 6.5, 7.0",
            "7.0, 7.0, 7.0, 6.5, 7.0",
            "0.0, 0.0, 0.0, 0.0, 0.0",
            "9.0, 9.0, 9.0, 9.0, 9.0",
            "8.5, 8.5, 9.0, 9.0, 9.0"
    })
    @DisplayName("Calculates IELTS Overall Band rounded to nearest 0.5 across all remainder cases")
    void shouldRoundIeltsOverallBandToNearestHalf(
            String tr, String cc, String lr, String gra, String expected
    ) {
        BigDecimal overall = BandScoreCalculator.calculateOverallScore(
                new BigDecimal(tr),
                new BigDecimal(cc),
                new BigDecimal(lr),
                new BigDecimal(gra),
                ExamSystem.IELTS_TASK2
        );

        assertThat(overall).isEqualByComparingTo(new BigDecimal(expected));
        assertThat(overall.scale()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.5", "9.5", "10.0", "6.3", "7.25", "5.1"})
    @DisplayName("Rejects IELTS scores outside [0.0, 9.0] or not in 0.5 increments")
    void shouldRejectInvalidIeltsScores(String invalidScore) {
        assertThatThrownBy(() -> BandScoreCalculator.validateCriterionScore(
                new BigDecimal(invalidScore), ExamSystem.IELTS_TASK2
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "IELTS Band {0} -> CEFR {1}")
    @CsvSource({
            "2.5, A1",
            "3.5, A2",
            "4.0, B1",
            "5.0, B1",
            "5.5, B2",
            "6.5, B2",
            "7.0, C1",
            "8.0, C1",
            "8.5, C2",
            "9.0, C2"
    })
    @DisplayName("Maps IELTS Overall Band accurately to CEFR level")
    void shouldMapIeltsBandToCefr(String band, String expectedCefr) {
        assertThat(BandScoreCalculator.mapToCefrLevel(new BigDecimal(band), ExamSystem.IELTS_TASK2))
                .isEqualTo(expectedCefr);
    }

    @ParameterizedTest(name = "VSTEP ({0}, {1}, {2}, {3}) -> overall {4}")
    @CsvSource({
            "4.0, 4.5, 4.0, 4.5, 4.5",
            "5.0, 5.0, 5.0, 5.0, 5.0",
            "6.5, 7.0, 7.0, 6.5, 7.0",
            "8.5, 8.5, 8.5, 9.0, 8.5",
            "8.5, 8.5, 9.0, 9.0, 9.0",
            "9.5, 10.0, 10.0, 9.5, 10.0",
            "10.0, 10.0, 10.0, 10.0, 10.0"
    })
    @DisplayName("Calculates VSTEP MOET overall score on 0.0-10.0 scale rounded to nearest 0.5")
    void shouldCalculateVstepOverallScore(
            String tf, String org, String vocab, String gram, String expected
    ) {
        BigDecimal overall = BandScoreCalculator.calculateOverallScore(
                new BigDecimal(tf),
                new BigDecimal(org),
                new BigDecimal(vocab),
                new BigDecimal(gram),
                ExamSystem.VSTEP_MOET
        );

        assertThat(overall).isEqualByComparingTo(new BigDecimal(expected));
        assertThat(overall.scale()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.5", "10.5", "11.0", "6.2", "8.75"})
    @DisplayName("Rejects VSTEP scores outside [0.0, 10.0] or not in 0.5 increments")
    void shouldRejectInvalidVstepScores(String invalidScore) {
        assertThatThrownBy(() -> BandScoreCalculator.validateCriterionScore(
                new BigDecimal(invalidScore), ExamSystem.VSTEP_MOET
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "VSTEP {0} -> {1}")
    @CsvSource({
            "3.5, BELOW_B1",
            "4.0, B1",
            "5.5, B1",
            "6.0, B2",
            "8.0, B2",
            "8.5, C1",
            "10.0, C1"
    })
    @DisplayName("Maps VSTEP MOET score accurately to B1/B2/C1 levels per Circular 01/2014/TT-BGDDT")
    void shouldMapVstepScoreToCefr(String score, String expectedLevel) {
        assertThat(BandScoreCalculator.mapToCefrLevel(new BigDecimal(score), ExamSystem.VSTEP_MOET))
                .isEqualTo(expectedLevel);
    }

    @Test
    @DisplayName("Rejects null criterion score")
    void shouldRejectNullScore() {
        assertThatThrownBy(() -> BandScoreCalculator.validateCriterionScore(null, ExamSystem.IELTS_TASK2))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
