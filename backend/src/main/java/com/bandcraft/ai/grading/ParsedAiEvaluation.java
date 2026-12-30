package com.bandcraft.ai.grading;

import java.math.BigDecimal;
import java.util.List;

public record ParsedAiEvaluation(
        CriterionFeedback taskResponse,
        CriterionFeedback coherenceCohesion,
        CriterionFeedback lexicalResource,
        CriterionFeedback grammaticalRange,
        String summaryFeedback,
        List<AnnotationItem> annotations,
        List<Band8UpgradeItem> band8Upgrades
) {

    public record CriterionFeedback(
            BigDecimal score,
            List<String> strengths,
            List<String> weaknesses,
            String comment
    ) {
    }

    public record AnnotationItem(
            String id,
            String category,
            String criterion,
            String originalText,
            int startIndex,
            int endIndex,
            String suggestedText,
            String explanation
    ) {
    }

    public record Band8UpgradeItem(
            String originalSentence,
            String upgradedSentence,
            List<String> improvements
    ) {
    }
}
