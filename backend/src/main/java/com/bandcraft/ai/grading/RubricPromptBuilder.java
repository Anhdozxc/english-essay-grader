package com.bandcraft.ai.grading;

import com.bandcraft.ai.user.FeedbackLanguage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Constructs a database-grounded system instruction + strict JSON response schema
 * combining official scoring rubrics and examiner-calibrated anchor essays.
 */
@Component
public class RubricPromptBuilder {

    public AiGraderRequest build(
            String modelName,
            ExamSystem examSystem,
            List<ScoringRubric> rubrics,
            List<AnchorEssay> anchorEssays,
            FeedbackLanguage feedbackLanguage,
            String promptTitle,
            String promptText,
            String essayContent,
            int wordCount
    ) {
        String systemInstruction = buildSystemInstruction(examSystem, rubrics, anchorEssays, feedbackLanguage);
        String userInput = buildUserInput(examSystem, promptTitle, promptText, essayContent, wordCount);
        Map<String, Object> responseSchema = buildResponseSchema(examSystem);

        return new AiGraderRequest(modelName, systemInstruction, userInput, responseSchema, examSystem);
    }

    private String buildSystemInstruction(
            ExamSystem examSystem,
            List<ScoringRubric> rubrics,
            List<AnchorEssay> anchorEssays,
            FeedbackLanguage feedbackLanguage
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a senior, certified English writing examiner for BandCraft AI.\n");
        sb.append("Exam System: ").append(examSystem.name())
                .append(" (").append(examSystem.getDisplayLabel()).append(")\n");
        sb.append("Scoring Scale: ").append(examSystem.getMinScore())
                .append(" to ").append(examSystem.getMaxScore())
                .append(" in strict 0.5 increments ONLY (e.g., 5.0, 5.5, 6.0, 6.5, 7.0).\n\n");

        sb.append("=== STRICT EXAMINER CALIBRATION RULES ===\n");
        sb.append("1. Grade STRICTLY and REALISTICALLY against the Official Rubric and Calibration Anchor Essays below. NEVER inflate scores or give generous praise for mediocre writing.\n");
        sb.append("2. Compare the student's essay directly against the Anchor Essays before locking each criterion score.\n");
        sb.append("3. Penalize under-length essays (<250 words for IELTS Task 2 / VSTEP Task 2), off-topic arguments, repetitive basic vocabulary, mechanical linking words, and frequent grammar/punctuation errors.\n");
        sb.append("4. Map the 4 official criteria onto these exact JSON keys:\n");
        sb.append("   - task_response: ").append(examSystem.getTaskResponseLabel()).append("\n");
        sb.append("   - coherence_cohesion: ").append(examSystem.getCoherenceLabel()).append("\n");
        sb.append("   - lexical_resource: ").append(examSystem.getLexicalLabel()).append("\n");
        sb.append("   - grammatical_range: ").append(examSystem.getGrammarLabel()).append("\n");
        sb.append("5. Provide 4 to 8 concrete inline annotations quoting exact substrings from the student essay in `original_text` (categorized as GRAMMAR, VOCABULARY, COHERENCE, or STRENGTH) and 2 to 4 Band 8.0+ / C1 upgraded sentences in `band8_upgrades`. ");
        sb.append("Ensure balanced coverage across GRAMMAR, VOCABULARY, and COHERENCE (include at least 1 VOCABULARY and 1 COHERENCE annotation whenever lexical or cohesion weaknesses exist, rather than only GRAMMAR).\n");

        if (feedbackLanguage == FeedbackLanguage.VI) {
            sb.append("6. LANGUAGE RULE: Write `summary_feedback`, all criterion `comment`, `strengths`, `weaknesses`, `annotations[].explanation`, and `band8_upgrades[].improvements` in clear, natural academic Vietnamese (giải thích tiếng Việt dễ hiểu, chính xác thuật ngữ học thuật). ");
            sb.append("HOWEVER, keep `annotations[].original_text`, `annotations[].suggested_text`, `band8_upgrades[].original_sentence`, and `band8_upgrades[].upgraded_sentence` strictly in natural Band 8.0+ / C1 academic English.\n\n");
        } else {
            sb.append("6. LANGUAGE RULE: Write all feedback, examiner comments, explanations, and sentence upgrades in crisp, authoritative academic English.\n\n");
        }

        sb.append("=== OFFICIAL SCORING RUBRIC (FROM DATABASE) ===\n");
        for (ScoringRubric rubric : rubrics) {
            sb.append("- ").append(rubric.getCriterionCode().name())
                    .append(" [").append(rubric.getCriterionName()).append("]")
                    .append(" (Version: ").append(rubric.getRubricVersion())
                    .append(", Source: ").append(rubric.getOfficialSource()).append(")\n");
            sb.append("  Descriptors: ").append(rubric.getDescriptorsJson()).append("\n");
        }
        sb.append("\n");

        sb.append("=== CALIBRATION ANCHOR ESSAYS (EXAMINER BENCHMARKS) ===\n");
        int idx = 1;
        for (AnchorEssay anchor : anchorEssays) {
            sb.append("Anchor #").append(idx++).append(" — ").append(anchor.getLevelLabel())
                    .append(" (Scores: TR=").append(anchor.getTaskResponseScore())
                    .append(", CC=").append(anchor.getCoherenceScore())
                    .append(", LR=").append(anchor.getLexicalScore())
                    .append(", GRA=").append(anchor.getGrammarScore())
                    .append(", Overall=").append(anchor.getOverallScore()).append(")\n");
            sb.append("Prompt: ").append(anchor.getPromptText()).append("\n");
            sb.append("Anchor Essay:\n").append(anchor.getEssayContent()).append("\n");
            sb.append("Examiner Rationale: ").append(anchor.getExaminerRationale()).append("\n\n");
        }

        sb.append("Return ONLY valid JSON matching the required response schema with zero extra commentary outside JSON.");
        return sb.toString();
    }

    private String buildUserInput(
            ExamSystem examSystem,
            String promptTitle,
            String promptText,
            String essayContent,
            int wordCount
    ) {
        return "Evaluate the following student essay strictly under " + examSystem.getDisplayLabel() + ".\n\n"
                + "=== ESSAY PROMPT ===\n"
                + "Title: " + (promptTitle == null || promptTitle.isBlank() ? "Academic Writing Task 2" : promptTitle) + "\n"
                + "Prompt Statement: " + (promptText == null || promptText.isBlank() ? "(Freeform academic essay prompt inferred from title/content)" : promptText) + "\n\n"
                + "=== STUDENT ESSAY (" + wordCount + " words) ===\n"
                + essayContent;
    }

    private Map<String, Object> buildResponseSchema(ExamSystem examSystem) {
        Map<String, Object> criterionSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "band", Map.of(
                                "type", "number",
                                "minimum", examSystem.getMinScore().doubleValue(),
                                "maximum", examSystem.getMaxScore().doubleValue()
                        ),
                        "strengths", Map.of("type", "array", "items", Map.of("type", "string")),
                        "weaknesses", Map.of("type", "array", "items", Map.of("type", "string")),
                        "comment", Map.of("type", "string")
                ),
                "required", List.of("band", "strengths", "weaknesses", "comment")
        );

        Map<String, Object> annotationSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "id", Map.of("type", "string"),
                        "category", Map.of("type", "string", "enum", List.of("GRAMMAR", "VOCABULARY", "COHERENCE", "STRENGTH")),
                        "criterion", Map.of("type", "string", "enum", List.of("TASK_RESPONSE", "COHERENCE_COHESION", "LEXICAL_RESOURCE", "GRAMMATICAL_RANGE")),
                        "original_text", Map.of("type", "string"),
                        "start_index", Map.of("type", "integer"),
                        "end_index", Map.of("type", "integer"),
                        "suggested_text", Map.of("type", "string"),
                        "explanation", Map.of("type", "string")
                ),
                "required", List.of("id", "category", "criterion", "original_text", "start_index", "end_index", "suggested_text", "explanation")
        );

        Map<String, Object> upgradeSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "original_sentence", Map.of("type", "string"),
                        "upgraded_sentence", Map.of("type", "string"),
                        "improvements", Map.of("type", "array", "items", Map.of("type", "string"))
                ),
                "required", List.of("original_sentence", "upgraded_sentence", "improvements")
        );

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("task_response", criterionSchema);
        properties.put("coherence_cohesion", criterionSchema);
        properties.put("lexical_resource", criterionSchema);
        properties.put("grammatical_range", criterionSchema);
        properties.put("overall_band", Map.of(
                "type", "number",
                "minimum", examSystem.getMinScore().doubleValue(),
                "maximum", examSystem.getMaxScore().doubleValue()
        ));
        properties.put("summary_feedback", Map.of("type", "string"));
        properties.put("annotations", Map.of("type", "array", "items", annotationSchema));
        properties.put("band8_upgrades", Map.of("type", "array", "items", upgradeSchema));

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("type", "object");
        root.put("properties", properties);
        root.put("required", List.of(
                "task_response",
                "coherence_cohesion",
                "lexical_resource",
                "grammatical_range",
                "overall_band",
                "summary_feedback",
                "annotations",
                "band8_upgrades"
        ));
        return root;
    }
}
