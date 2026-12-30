package com.bandcraft.ai.grading;

import com.bandcraft.ai.common.exception.ResourceNotFoundException;
import com.bandcraft.ai.essay.Essay;
import com.bandcraft.ai.essay.EssayRepository;
import com.bandcraft.ai.essay.WordCounter;
import com.bandcraft.ai.grading.dto.GradeEssayRequest;
import com.bandcraft.ai.grading.dto.GradingEvaluationResponse;
import com.bandcraft.ai.prompt.WritingPrompt;
import com.bandcraft.ai.prompt.WritingPromptRepository;
import com.bandcraft.ai.user.FeedbackLanguage;
import com.bandcraft.ai.user.PlanType;
import com.bandcraft.ai.user.User;
import com.bandcraft.ai.user.UserRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GradingService {

    public static final int MIN_GRADING_WORDS = 50;
    public static final int MAX_GRADING_WORDS = 1000;

    private static final Logger log = LoggerFactory.getLogger(GradingService.class);

    private final EssayRepository essayRepository;
    private final WritingPromptRepository writingPromptRepository;
    private final UserRepository userRepository;
    private final ScoringRubricRepository scoringRubricRepository;
    private final AnchorEssayRepository anchorEssayRepository;
    private final SubmissionVersionRepository submissionVersionRepository;
    private final AiEvaluationRepository aiEvaluationRepository;
    private final RubricPromptBuilder rubricPromptBuilder;
    private final AiGraderClient aiGraderClient;
    private final AiEvaluationParser aiEvaluationParser;
    private final GradingPersistenceService persistenceService;
    private final GeminiProperties geminiProperties;
    private final ObjectMapper objectMapper;

    public GradingService(
            EssayRepository essayRepository,
            WritingPromptRepository writingPromptRepository,
            UserRepository userRepository,
            ScoringRubricRepository scoringRubricRepository,
            AnchorEssayRepository anchorEssayRepository,
            SubmissionVersionRepository submissionVersionRepository,
            AiEvaluationRepository aiEvaluationRepository,
            RubricPromptBuilder rubricPromptBuilder,
            AiGraderClient aiGraderClient,
            AiEvaluationParser aiEvaluationParser,
            GradingPersistenceService persistenceService,
            GeminiProperties geminiProperties,
            ObjectMapper objectMapper
    ) {
        this.essayRepository = essayRepository;
        this.writingPromptRepository = writingPromptRepository;
        this.userRepository = userRepository;
        this.scoringRubricRepository = scoringRubricRepository;
        this.anchorEssayRepository = anchorEssayRepository;
        this.submissionVersionRepository = submissionVersionRepository;
        this.aiEvaluationRepository = aiEvaluationRepository;
        this.rubricPromptBuilder = rubricPromptBuilder;
        this.aiGraderClient = aiGraderClient;
        this.aiEvaluationParser = aiEvaluationParser;
        this.persistenceService = persistenceService;
        this.geminiProperties = geminiProperties;
        this.objectMapper = objectMapper;
    }

    public GradingEvaluationResponse gradeEssay(UUID userId, UUID essayId, GradeEssayRequest request) {
        GradeEssayRequest safeRequest = request == null ? new GradeEssayRequest(ExamSystem.IELTS_TASK2, null, null) : request;
        ExamSystem examSystem = safeRequest.resolvedExamSystem();

        Essay essay = loadOwnedEssay(userId, essayId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        String essayContent = (safeRequest.content() != null) ? safeRequest.content() : essay.getDraftContent();
        int wordCount = WordCounter.countWords(essayContent);
        validateGradingWordCount(wordCount);

        int timeSpentSeconds = safeRequest.timeSpentSeconds() != null
                ? safeRequest.timeSpentSeconds()
                : essay.getTimeSpentSeconds();

        WritingPrompt linkedPrompt = essay.getPromptId() == null
                ? null
                : writingPromptRepository.findById(essay.getPromptId()).orElse(null);

        String promptTitle = linkedPrompt != null ? linkedPrompt.getTitle() : essay.getTitle();
        String promptText = resolvePromptText(essay, linkedPrompt);

        List<ScoringRubric> rubrics = scoringRubricRepository
                .findByExamSystemAndActiveTrueOrderByCriterionCodeAsc(examSystem);
        if (rubrics.isEmpty()) {
            throw new IllegalStateException("No active scoring rubrics configured for " + examSystem.name());
        }
        String rubricVersion = rubrics.get(0).getRubricVersion();

        List<AnchorEssay> anchorEssays = anchorEssayRepository
                .findByExamSystemAndActiveTrueOrderByOverallScoreAsc(examSystem);

        FeedbackLanguage feedbackLanguage = user.getFeedbackLanguage() == null
                ? FeedbackLanguage.VI
                : user.getFeedbackLanguage();
        String selectedModel = resolveModelForUser(user);

        AiGraderRequest graderRequest = rubricPromptBuilder.build(
                selectedModel,
                examSystem,
                rubrics,
                anchorEssays,
                feedbackLanguage,
                promptTitle,
                promptText,
                essayContent,
                wordCount
        );

        GradedExecution execution = invokeAiWithRetry(graderRequest, examSystem, essayContent);
        ParsedAiEvaluation parsed = execution.parsed();
        AiGraderResult rawResult = execution.graderResult();

        // Authoritative backend calculation: NEVER trust the LLM's self-reported overall score
        BigDecimal authoritativeOverall = BandScoreCalculator.calculateOverallScore(
                parsed.taskResponse().score(),
                parsed.coherenceCohesion().score(),
                parsed.lexicalResource().score(),
                parsed.grammaticalRange().score(),
                examSystem
        );
        String cefrLevel = BandScoreCalculator.mapToCefrLevel(authoritativeOverall, examSystem);

        String criteriaJson = serializeCriteriaFeedback(parsed);
        String annotationsJson = writeJsonSafely(parsed.annotations());
        String upgradesJson = writeJsonSafely(parsed.band8Upgrades());

        GradingPersistenceService.SavedGradingBundle saved = persistenceService.saveSuccessfulGrading(
                userId,
                essayId,
                essayContent,
                wordCount,
                timeSpentSeconds,
                examSystem,
                feedbackLanguage,
                rubricVersion,
                anchorEssays.size(),
                parsed,
                authoritativeOverall,
                cefrLevel,
                rawResult,
                criteriaJson,
                annotationsJson,
                upgradesJson
        );

        return toResponse(saved.essay(), saved.version(), saved.evaluation(), linkedPrompt, parsed);
    }

    @Transactional(readOnly = true)
    public GradingEvaluationResponse getLatestEvaluation(UUID userId, UUID essayId) {
        Essay essay = loadOwnedEssay(userId, essayId);

        SubmissionVersion latestVersion = submissionVersionRepository
                .findTopByEssayIdOrderByVersionNoDesc(essayId)
                .orElseThrow(() -> new ResourceNotFoundException("This essay has not been graded yet."));

        AiEvaluation evaluation = aiEvaluationRepository
                .findBySubmissionVersionId(latestVersion.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation record not found for latest submission."));

        WritingPrompt linkedPrompt = essay.getPromptId() == null
                ? null
                : writingPromptRepository.findById(essay.getPromptId()).orElse(null);

        ParsedAiEvaluation parsed = reconstructParsedEvaluation(evaluation);
        return toResponse(essay, latestVersion, evaluation, linkedPrompt, parsed);
    }

    private Essay loadOwnedEssay(UUID userId, UUID essayId) {
        Essay essay = essayRepository.findById(essayId)
                .orElseThrow(() -> new ResourceNotFoundException("Essay not found."));
        if (!essay.getUserId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to access this essay.");
        }
        return essay;
    }

    private void validateGradingWordCount(int wordCount) {
        if (wordCount < MIN_GRADING_WORDS) {
            throw new IllegalArgumentException(
                    "Essay is too short to grade (" + wordCount + " words). Minimum required length is "
                            + MIN_GRADING_WORDS + " words."
            );
        }
        if (wordCount > MAX_GRADING_WORDS) {
            throw new IllegalArgumentException(
                    "Essay exceeds maximum length (" + wordCount + " words). Maximum allowed length is "
                            + MAX_GRADING_WORDS + " words."
            );
        }
    }

    private String resolveModelForUser(User user) {
        if (user.getPlanType() == PlanType.PRO) {
            return geminiProperties.getModelPro();
        }
        return geminiProperties.getModelFree();
    }

    private String resolvePromptText(Essay essay, WritingPrompt linkedPrompt) {
        if (linkedPrompt != null && linkedPrompt.getPromptText() != null && !linkedPrompt.getPromptText().isBlank()) {
            return linkedPrompt.getPromptText();
        }
        if (essay.getCustomPromptText() != null && !essay.getCustomPromptText().isBlank()) {
            return essay.getCustomPromptText();
        }
        return essay.getTitle();
    }

    private record GradedExecution(AiGraderResult graderResult, ParsedAiEvaluation parsed) {
    }

    private GradedExecution invokeAiWithRetry(
            AiGraderRequest primaryRequest,
            ExamSystem examSystem,
            String essayContent
    ) {
        int maxAttempts = 1 + geminiProperties.getMaxRetries();
        List<String> modelPlan = buildModelAttemptPlan(primaryRequest.modelName(), maxAttempts);
        RuntimeException lastError = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            String candidateModel = modelPlan.get(attempt - 1);
            AiGraderRequest attemptRequest = candidateModel.equals(primaryRequest.modelName())
                    ? primaryRequest
                    : new AiGraderRequest(
                            candidateModel,
                            primaryRequest.systemInstruction(),
                            primaryRequest.userInput(),
                            primaryRequest.responseSchema(),
                            primaryRequest.examSystem()
                    );
            try {
                AiGraderResult result = aiGraderClient.grade(attemptRequest);
                ParsedAiEvaluation parsed = aiEvaluationParser.parse(result.rawJson(), examSystem, essayContent);
                return new GradedExecution(result, parsed);
            } catch (AiProviderUnavailableException ex) {
                lastError = ex;
                log.warn(
                        "AI grading attempt {}/{} failed on model={}: {}",
                        attempt, maxAttempts, candidateModel, ex.getMessage()
                );
                if (!ex.isRetryable() || attempt >= maxAttempts) {
                    break;
                }
                sleepBackoff(attempt);
            } catch (AiEvaluationParseException ex) {
                lastError = ex;
                log.warn(
                        "AI response parse failed on attempt {}/{} (model={}): {}",
                        attempt, maxAttempts, candidateModel, ex.getMessage()
                );
                if (attempt >= maxAttempts) {
                    break;
                }
                sleepBackoff(attempt);
            }
        }

        if (lastError instanceof AiProviderUnavailableException unavailable) {
            throw unavailable;
        }
        throw new AiProviderUnavailableException(
                "AI evaluation failed after " + maxAttempts + " attempts.",
                lastError,
                false
        );
    }

    private List<String> buildModelAttemptPlan(String primaryModel, int maxAttempts) {
        List<String> orderedUnique = new java.util.ArrayList<>();
        orderedUnique.add(primaryModel);
        if (geminiProperties.getFallbackModels() != null) {
            for (String fallback : geminiProperties.getFallbackModels()) {
                if (fallback != null && !fallback.isBlank() && !orderedUnique.contains(fallback)) {
                    orderedUnique.add(fallback);
                }
            }
        }

        List<String> plan = new java.util.ArrayList<>(maxAttempts);
        for (int i = 0; i < maxAttempts; i++) {
            plan.add(orderedUnique.get(Math.min(i, orderedUnique.size() - 1)));
        }
        return plan;
    }

    private void sleepBackoff(int attempt) {
        long delayMs = geminiProperties.getRetryBackoffMs() * attempt;
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private String serializeCriteriaFeedback(ParsedAiEvaluation parsed) {
        Map<String, ParsedAiEvaluation.CriterionFeedback> map = new LinkedHashMap<>();
        map.put("taskResponse", parsed.taskResponse());
        map.put("coherenceCohesion", parsed.coherenceCohesion());
        map.put("lexicalResource", parsed.lexicalResource());
        map.put("grammaticalRange", parsed.grammaticalRange());
        return writeJsonSafely(map);
    }

    private String writeJsonSafely(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize AI evaluation JSON payload.", ex);
        }
    }

    private ParsedAiEvaluation reconstructParsedEvaluation(AiEvaluation evaluation) {
        Map<String, ParsedAiEvaluation.CriterionFeedback> criteriaMap = readCriteriaMap(evaluation);
        List<ParsedAiEvaluation.AnnotationItem> annotations = readList(
                evaluation.getAnnotationsJson(),
                new TypeReference<>() {
                }
        );
        List<ParsedAiEvaluation.Band8UpgradeItem> upgrades = readList(
                evaluation.getBand8UpgradesJson(),
                new TypeReference<>() {
                }
        );

        ParsedAiEvaluation.CriterionFeedback tr = criteriaMap.getOrDefault(
                "taskResponse",
                new ParsedAiEvaluation.CriterionFeedback(evaluation.getTaskResponse(), List.of(), List.of(), "")
        );
        ParsedAiEvaluation.CriterionFeedback cc = criteriaMap.getOrDefault(
                "coherenceCohesion",
                new ParsedAiEvaluation.CriterionFeedback(evaluation.getCoherenceCohesion(), List.of(), List.of(), "")
        );
        ParsedAiEvaluation.CriterionFeedback lr = criteriaMap.getOrDefault(
                "lexicalResource",
                new ParsedAiEvaluation.CriterionFeedback(evaluation.getLexicalResource(), List.of(), List.of(), "")
        );
        ParsedAiEvaluation.CriterionFeedback gra = criteriaMap.getOrDefault(
                "grammaticalRange",
                new ParsedAiEvaluation.CriterionFeedback(evaluation.getGrammaticalRange(), List.of(), List.of(), "")
        );

        return new ParsedAiEvaluation(tr, cc, lr, gra, evaluation.getSummaryFeedback(), annotations, upgrades);
    }

    private Map<String, ParsedAiEvaluation.CriterionFeedback> readCriteriaMap(AiEvaluation evaluation) {
        try {
            return objectMapper.readValue(
                    evaluation.getCriteriaFeedbackJson(),
                    new TypeReference<>() {
                    }
            );
        } catch (Exception ex) {
            log.warn("Could not deserialize criteria_feedback_json for evaluation {}: {}", evaluation.getId(), ex.getMessage());
            return Collections.emptyMap();
        }
    }

    private <T> List<T> readList(String json, TypeReference<List<T>> typeRef) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            List<T> result = objectMapper.readValue(json, typeRef);
            return result == null ? List.of() : result;
        } catch (Exception ex) {
            log.warn("Could not deserialize JSON list: {}", ex.getMessage());
            return List.of();
        }
    }

    private GradingEvaluationResponse toResponse(
            Essay essay,
            SubmissionVersion version,
            AiEvaluation evaluation,
            WritingPrompt linkedPrompt,
            ParsedAiEvaluation parsed
    ) {
        ExamSystem examSystem = evaluation.getExamSystem();
        String promptTitle = linkedPrompt != null ? linkedPrompt.getTitle() : essay.getTitle();
        String promptText = resolvePromptText(essay, linkedPrompt);

        GradingEvaluationResponse.CriteriaBreakdown criteria = new GradingEvaluationResponse.CriteriaBreakdown(
                new GradingEvaluationResponse.CriterionScoreDto(
                        CriterionCode.TASK_RESPONSE.name(),
                        examSystem.getTaskResponseLabel(),
                        evaluation.getTaskResponse(),
                        parsed.taskResponse().strengths(),
                        parsed.taskResponse().weaknesses(),
                        parsed.taskResponse().comment()
                ),
                new GradingEvaluationResponse.CriterionScoreDto(
                        CriterionCode.COHERENCE_COHESION.name(),
                        examSystem.getCoherenceLabel(),
                        evaluation.getCoherenceCohesion(),
                        parsed.coherenceCohesion().strengths(),
                        parsed.coherenceCohesion().weaknesses(),
                        parsed.coherenceCohesion().comment()
                ),
                new GradingEvaluationResponse.CriterionScoreDto(
                        CriterionCode.LEXICAL_RESOURCE.name(),
                        examSystem.getLexicalLabel(),
                        evaluation.getLexicalResource(),
                        parsed.lexicalResource().strengths(),
                        parsed.lexicalResource().weaknesses(),
                        parsed.lexicalResource().comment()
                ),
                new GradingEvaluationResponse.CriterionScoreDto(
                        CriterionCode.GRAMMATICAL_RANGE.name(),
                        examSystem.getGrammarLabel(),
                        evaluation.getGrammaticalRange(),
                        parsed.grammaticalRange().strengths(),
                        parsed.grammaticalRange().weaknesses(),
                        parsed.grammaticalRange().comment()
                )
        );

        List<GradingEvaluationResponse.AnnotationDto> annotationDtos = parsed.annotations().stream()
                .map(item -> new GradingEvaluationResponse.AnnotationDto(
                        item.id(),
                        item.category(),
                        item.criterion(),
                        item.originalText(),
                        item.startIndex(),
                        item.endIndex(),
                        item.suggestedText(),
                        item.explanation()
                ))
                .toList();

        List<GradingEvaluationResponse.Band8UpgradeDto> upgradeDtos = parsed.band8Upgrades().stream()
                .map(item -> new GradingEvaluationResponse.Band8UpgradeDto(
                        item.originalSentence(),
                        item.upgradedSentence(),
                        item.improvements()
                ))
                .toList();

        int grammarCount = 0;
        int lexicalCount = 0;
        int coherenceCount = 0;
        int strengthCount = 0;
        for (GradingEvaluationResponse.AnnotationDto dto : annotationDtos) {
            switch (dto.category()) {
                case "GRAMMAR" -> grammarCount++;
                case "VOCABULARY" -> lexicalCount++;
                case "COHERENCE" -> coherenceCount++;
                case "STRENGTH" -> strengthCount++;
                default -> grammarCount++;
            }
        }

        GradingEvaluationResponse.AnnotationCounts counts = new GradingEvaluationResponse.AnnotationCounts(
                grammarCount,
                lexicalCount,
                coherenceCount,
                strengthCount,
                annotationDtos.size()
        );

        return new GradingEvaluationResponse(
                evaluation.getId(),
                essay.getId(),
                version.getId(),
                version.getVersionNo(),
                essay.getTitle(),
                promptTitle,
                promptText,
                version.getContent(),
                version.getWordCount(),
                version.getTimeSpentSeconds(),
                examSystem,
                examSystem.getDisplayLabel(),
                examSystem.getMaxScore(),
                evaluation.getOverallBand(),
                evaluation.getCefrLevel(),
                BandScoreCalculator.describeCefrLevel(evaluation.getCefrLevel(), examSystem),
                evaluation.getRubricVersion(),
                evaluation.getAnchorCountUsed(),
                evaluation.getFeedbackLanguage(),
                evaluation.getModelName(),
                evaluation.getPromptTokens(),
                evaluation.getCompletionTokens(),
                evaluation.getLatencyMs(),
                criteria,
                evaluation.getSummaryFeedback(),
                annotationDtos,
                upgradeDtos,
                counts,
                evaluation.getCreatedAt()
        );
    }
}
