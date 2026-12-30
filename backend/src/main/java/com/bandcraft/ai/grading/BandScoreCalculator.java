package com.bandcraft.ai.grading;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Deterministic backend authority for score validation, official half-point rounding,
 * and CEFR / VSTEP Circular 01/2014/TT-BGDDT level mapping.
 */
public final class BandScoreCalculator {

    private static final BigDecimal TWO = new BigDecimal("2");
    private static final BigDecimal FOUR = new BigDecimal("4");

    private BandScoreCalculator() {
    }

    public static BigDecimal validateCriterionScore(BigDecimal score, ExamSystem examSystem) {
        if (examSystem == null) {
            throw new IllegalArgumentException("ExamSystem must not be null.");
        }
        if (score == null) {
            throw new IllegalArgumentException("Criterion score must not be null.");
        }
        if (score.compareTo(examSystem.getMinScore()) < 0 || score.compareTo(examSystem.getMaxScore()) > 0) {
            throw new IllegalArgumentException(
                    "Criterion score " + score + " is out of valid range ["
                            + examSystem.getMinScore() + ", " + examSystem.getMaxScore()
                            + "] for " + examSystem.name() + "."
            );
        }
        BigDecimal doubled = score.multiply(TWO);
        if (doubled.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalArgumentException(
                    "Criterion score " + score + " must be in 0.5 increments for " + examSystem.name() + "."
            );
        }
        return score.setScale(1, RoundingMode.UNNECESSARY);
    }

    /**
     * Calculates authoritative overall score rounded to the nearest 0.5 (half-up):
     *   .000 -> .0, .125 -> .0, .250 -> .5, .375 -> .5,
     *   .500 -> .5, .625 -> .5, .750 -> +1.0, .875 -> +1.0
     */
    public static BigDecimal calculateOverallScore(
            BigDecimal taskResponse,
            BigDecimal coherenceCohesion,
            BigDecimal lexicalResource,
            BigDecimal grammaticalRange,
            ExamSystem examSystem
    ) {
        BigDecimal tr = validateCriterionScore(taskResponse, examSystem);
        BigDecimal cc = validateCriterionScore(coherenceCohesion, examSystem);
        BigDecimal lr = validateCriterionScore(lexicalResource, examSystem);
        BigDecimal gra = validateCriterionScore(grammaticalRange, examSystem);

        BigDecimal average = tr.add(cc).add(lr).add(gra)
                .divide(FOUR, 4, RoundingMode.UNNECESSARY);

        BigDecimal roundedHalves = average.multiply(TWO)
                .setScale(0, RoundingMode.HALF_UP);

        return roundedHalves.divide(TWO, 1, RoundingMode.UNNECESSARY);
    }

    public static String mapToCefrLevel(BigDecimal overallScore, ExamSystem examSystem) {
        BigDecimal validated = validateCriterionScore(overallScore, examSystem);
        double value = validated.doubleValue();

        if (examSystem == ExamSystem.VSTEP_MOET) {
            // Circular 01/2014/TT-BGDDT: B1 (4.0-5.5), B2 (6.0-8.0), C1 (8.5-10.0)
            if (value >= 8.5) {
                return "C1";
            }
            if (value >= 6.0) {
                return "B2";
            }
            if (value >= 4.0) {
                return "B1";
            }
            return "BELOW_B1";
        }

        // Official IELTS -> CEFR alignment
        if (value >= 8.5) {
            return "C2";
        }
        if (value >= 7.0) {
            return "C1";
        }
        if (value >= 5.5) {
            return "B2";
        }
        if (value >= 4.0) {
            return "B1";
        }
        if (value >= 3.0) {
            return "A2";
        }
        return "A1";
    }

    public static String describeCefrLevel(String cefrLevel, ExamSystem examSystem) {
        if (examSystem == ExamSystem.VSTEP_MOET) {
            return switch (cefrLevel) {
                case "C1" -> "VSTEP C1 (Bậc 5/6) — Effective Operational Proficiency";
                case "B2" -> "VSTEP B2 (Bậc 4/6) — Upper Intermediate Academic Command";
                case "B1" -> "VSTEP B1 (Bậc 3/6) — Intermediate Threshold Proficiency";
                default -> "Below VSTEP B1 — Foundational Development Needed";
            };
        }
        return switch (cefrLevel) {
            case "C2" -> "CEFR C2 — Expert / Mastery User";
            case "C1" -> "CEFR C1 — Good to Very Good Academic User";
            case "B2" -> "CEFR B2 — Competent Academic User";
            case "B1" -> "CEFR B1 — Modest User";
            case "A2" -> "CEFR A2 — Limited User";
            default -> "CEFR A1 — Basic User";
        };
    }
}
