package com.bandcraft.ai.grading.dto;

import com.bandcraft.ai.grading.ExamSystem;
import com.bandcraft.ai.user.FeedbackLanguage;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record GradingEvaluationResponse(
        UUID evaluationId,
        UUID essayId,
        UUID submissionVersionId,
        int versionNo,
        String essayTitle,
        String promptTitle,
        String promptText,
        String essayContent,
        int wordCount,
        int timeSpentSeconds,
        ExamSystem examSystem,
        String examSystemLabel,
        BigDecimal scaleMax,
        BigDecimal overallScore,
        String cefrLevel,
        String cefrDescription,
        String rubricVersion,
        int anchorCountUsed,
        FeedbackLanguage feedbackLanguage,
        String modelName,
        int promptTokens,
        int completionTokens,
        int latencyMs,
        CriteriaBreakdown criteria,
        String summaryFeedback,
        List<AnnotationDto> annotations,
        List<Band8UpgradeDto> band8Upgrades,
        AnnotationCounts annotationCounts,
        Instant evaluatedAt
) {

    public record CriteriaBreakdown(
            CriterionScoreDto taskResponse,
            CriterionScoreDto coherenceCohesion,
            CriterionScoreDto lexicalResource,
            CriterionScoreDto grammaticalRange
    ) {
    }

    public record CriterionScoreDto(
            String code,
            String label,
            BigDecimal score,
            List<String> strengths,
            List<String> weaknesses,
            String comment
    ) {
    }

    public record AnnotationDto(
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

    public record Band8UpgradeDto(
            String originalSentence,
            String upgradedSentence,
            List<String> improvements
    ) {
    }

    public record AnnotationCounts(
            int grammar,
            int lexical,
            int coherence,
            int strength,
            int total
    ) {
    }
}
