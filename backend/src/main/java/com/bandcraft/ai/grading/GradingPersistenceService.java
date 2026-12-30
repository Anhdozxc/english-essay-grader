package com.bandcraft.ai.grading;

import com.bandcraft.ai.common.exception.ResourceNotFoundException;
import com.bandcraft.ai.essay.Essay;
import com.bandcraft.ai.essay.EssayRepository;
import com.bandcraft.ai.essay.EssayStatus;
import com.bandcraft.ai.user.FeedbackLanguage;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Isolated transactional persistence boundary so database connections are never
 * held open while external Gemini HTTP requests execute, while guaranteeing atomic
 * writes across submission_versions, ai_evaluations, and essays.
 */
@Service
public class GradingPersistenceService {

    private final EssayRepository essayRepository;
    private final SubmissionVersionRepository submissionVersionRepository;
    private final AiEvaluationRepository aiEvaluationRepository;

    public GradingPersistenceService(
            EssayRepository essayRepository,
            SubmissionVersionRepository submissionVersionRepository,
            AiEvaluationRepository aiEvaluationRepository
    ) {
        this.essayRepository = essayRepository;
        this.submissionVersionRepository = submissionVersionRepository;
        this.aiEvaluationRepository = aiEvaluationRepository;
    }

    public record SavedGradingBundle(
            Essay essay,
            SubmissionVersion version,
            AiEvaluation evaluation
    ) {
    }

    @Transactional
    public SavedGradingBundle saveSuccessfulGrading(
            UUID userId,
            UUID essayId,
            String essayContent,
            int wordCount,
            int timeSpentSeconds,
            ExamSystem examSystem,
            FeedbackLanguage feedbackLanguage,
            String rubricVersion,
            int anchorCountUsed,
            ParsedAiEvaluation parsed,
            BigDecimal overallScore,
            String cefrLevel,
            AiGraderResult graderResult,
            String criteriaFeedbackJson,
            String annotationsJson,
            String band8UpgradesJson
    ) {
        Essay essay = essayRepository.findById(essayId)
                .orElseThrow(() -> new ResourceNotFoundException("Essay not found."));
        if (!essay.getUserId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to grade this essay.");
        }

        int nextVersionNo = submissionVersionRepository.findTopByEssayIdOrderByVersionNoDesc(essayId)
                .map(existing -> existing.getVersionNo() + 1)
                .orElse(1);

        SubmissionVersion version = new SubmissionVersion();
        version.setEssayId(essayId);
        version.setVersionNo(nextVersionNo);
        version.setContent(essayContent);
        version.setWordCount(wordCount);
        version.setTimeSpentSeconds(timeSpentSeconds);
        SubmissionVersion savedVersion = submissionVersionRepository.saveAndFlush(version);

        AiEvaluation evaluation = new AiEvaluation();
        evaluation.setSubmissionVersionId(savedVersion.getId());
        evaluation.setTaskResponse(parsed.taskResponse().score());
        evaluation.setCoherenceCohesion(parsed.coherenceCohesion().score());
        evaluation.setLexicalResource(parsed.lexicalResource().score());
        evaluation.setGrammaticalRange(parsed.grammaticalRange().score());
        evaluation.setOverallBand(overallScore);
        evaluation.setExamSystem(examSystem);
        evaluation.setCefrLevel(cefrLevel);
        evaluation.setFeedbackLanguage(feedbackLanguage);
        evaluation.setSummaryFeedback(parsed.summaryFeedback());
        evaluation.setCriteriaFeedbackJson(criteriaFeedbackJson);
        evaluation.setAnnotationsJson(annotationsJson);
        evaluation.setBand8UpgradesJson(band8UpgradesJson);
        evaluation.setModelName(graderResult.modelName());
        evaluation.setRubricVersion(rubricVersion);
        evaluation.setAnchorCountUsed(anchorCountUsed);
        evaluation.setPromptTokens(graderResult.promptTokens());
        evaluation.setCompletionTokens(graderResult.completionTokens());
        evaluation.setLatencyMs(graderResult.latencyMs());
        AiEvaluation savedEvaluation = aiEvaluationRepository.saveAndFlush(evaluation);

        essay.setDraftContent(essayContent);
        essay.setWordCount(wordCount);
        essay.setTimeSpentSeconds(timeSpentSeconds);
        essay.setLatestVersionNo(nextVersionNo);
        essay.setLatestOverallBand(overallScore);
        essay.setStatus(EssayStatus.GRADED);
        essay.touchUpdatedAt();
        Essay savedEssay = essayRepository.saveAndFlush(essay);

        return new SavedGradingBundle(savedEssay, savedVersion, savedEvaluation);
    }
}
