package com.bandcraft.ai.grading;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Strictly parses and validates raw LLM JSON output into domain evaluation structures.
 * Automatically unwraps markdown code fences if present and enforces rubric scale rules.
 */
@Component
public class AiEvaluationParser {

    private static final Set<String> VALID_CATEGORIES = Set.of("GRAMMAR", "VOCABULARY", "COHERENCE", "STRENGTH");
    private static final Set<String> VALID_CRITERIA = Set.of(
            "TASK_RESPONSE", "COHERENCE_COHESION", "LEXICAL_RESOURCE", "GRAMMATICAL_RANGE"
    );

    private final ObjectMapper objectMapper;

    public AiEvaluationParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ParsedAiEvaluation parse(String rawResponse, ExamSystem examSystem, String essayContent) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new AiEvaluationParseException("AI returned an empty evaluation JSON payload.");
        }

        String cleanedJson = stripMarkdownFences(rawResponse);
        JsonNode root;
        try {
            root = objectMapper.readTree(cleanedJson);
        } catch (JsonProcessingException ex) {
            throw new AiEvaluationParseException("Failed to parse AI evaluation JSON: " + ex.getOriginalMessage(), ex);
        }

        if (root == null || !root.isObject()) {
            throw new AiEvaluationParseException("AI evaluation JSON root must be an object.");
        }

        ParsedAiEvaluation.CriterionFeedback tr = parseCriterion(root, "task_response", examSystem);
        ParsedAiEvaluation.CriterionFeedback cc = parseCriterion(root, "coherence_cohesion", examSystem);
        ParsedAiEvaluation.CriterionFeedback lr = parseCriterion(root, "lexical_resource", examSystem);
        ParsedAiEvaluation.CriterionFeedback gra = parseCriterion(root, "grammatical_range", examSystem);

        String summaryFeedback = requireNonBlankText(root, "summary_feedback");
        List<ParsedAiEvaluation.AnnotationItem> annotations = parseAnnotations(root, essayContent);
        List<ParsedAiEvaluation.Band8UpgradeItem> upgrades = parseUpgrades(root);

        return new ParsedAiEvaluation(tr, cc, lr, gra, summaryFeedback, annotations, upgrades);
    }

    static String stripMarkdownFences(String raw) {
        String trimmed = raw.strip();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline > 0) {
                trimmed = trimmed.substring(firstNewline + 1);
            } else {
                trimmed = trimmed.substring(3);
            }
            int closingFence = trimmed.lastIndexOf("```");
            if (closingFence >= 0) {
                trimmed = trimmed.substring(0, closingFence);
            }
            trimmed = trimmed.strip();
        }

        int firstBrace = trimmed.indexOf('{');
        int lastBrace = trimmed.lastIndexOf('}');
        if (firstBrace > 0 && lastBrace > firstBrace) {
            return trimmed.substring(firstBrace, lastBrace + 1).strip();
        }
        return trimmed;
    }

    private ParsedAiEvaluation.CriterionFeedback parseCriterion(
            JsonNode root,
            String fieldName,
            ExamSystem examSystem
    ) {
        JsonNode node = root.get(fieldName);
        if (node == null || !node.isObject()) {
            throw new AiEvaluationParseException("Missing required criterion object '" + fieldName + "'.");
        }

        JsonNode scoreNode = node.has("band") ? node.get("band") : node.get("score");
        if (scoreNode == null || !scoreNode.isNumber()) {
            throw new AiEvaluationParseException("Missing numeric score ('band') in criterion '" + fieldName + "'.");
        }

        BigDecimal rawScore = scoreNode.decimalValue();
        BigDecimal validatedScore;
        try {
            validatedScore = BandScoreCalculator.validateCriterionScore(rawScore, examSystem);
        } catch (IllegalArgumentException ex) {
            throw new AiEvaluationParseException(
                    "Invalid score in criterion '" + fieldName + "': " + ex.getMessage(),
                    ex
            );
        }

        String comment = requireNonBlankText(node, "comment", fieldName + ".comment");
        List<String> strengths = readStringList(node.get("strengths"));
        List<String> weaknesses = readStringList(node.get("weaknesses"));

        return new ParsedAiEvaluation.CriterionFeedback(validatedScore, strengths, weaknesses, comment);
    }

    private List<ParsedAiEvaluation.AnnotationItem> parseAnnotations(JsonNode root, String essayContent) {
        JsonNode annotationsNode = root.get("annotations");
        if (annotationsNode == null || !annotationsNode.isArray()) {
            throw new AiEvaluationParseException("Missing required array field 'annotations'.");
        }

        List<ParsedAiEvaluation.AnnotationItem> items = new ArrayList<>();
        int index = 1;
        for (JsonNode item : annotationsNode) {
            if (!item.isObject()) {
                continue;
            }
            String id = getOptionalText(item, "id");
            if (id.isBlank()) {
                id = "ann-" + index;
            }
            String category = normalizeCategory(getOptionalText(item, "category"));
            String criterion = normalizeCriterion(getOptionalText(item, "criterion"), category);
            String originalText = requireNonBlankText(item, "original_text", "annotations[" + (index - 1) + "].original_text");
            String suggestedText = getOptionalText(item, "suggested_text");
            String explanation = requireNonBlankText(item, "explanation", "annotations[" + (index - 1) + "].explanation");

            int startIndex = item.has("start_index") && item.get("start_index").isInt()
                    ? Math.max(0, item.get("start_index").asInt())
                    : 0;
            int endIndex = item.has("end_index") && item.get("end_index").isInt()
                    ? Math.max(startIndex, item.get("end_index").asInt())
                    : startIndex + originalText.length();

            // Reconcile offsets with actual essay content when exact match is found
            if (essayContent != null && !essayContent.isEmpty()) {
                int located = essayContent.indexOf(originalText);
                if (located >= 0) {
                    startIndex = located;
                    endIndex = located + originalText.length();
                }
            }

            items.add(new ParsedAiEvaluation.AnnotationItem(
                    id, category, criterion, originalText, startIndex, endIndex, suggestedText, explanation
            ));
            index++;
        }
        return items;
    }

    private List<ParsedAiEvaluation.Band8UpgradeItem> parseUpgrades(JsonNode root) {
        JsonNode upgradesNode = root.get("band8_upgrades");
        if (upgradesNode == null || !upgradesNode.isArray()) {
            throw new AiEvaluationParseException("Missing required array field 'band8_upgrades'.");
        }

        List<ParsedAiEvaluation.Band8UpgradeItem> items = new ArrayList<>();
        int index = 0;
        for (JsonNode item : upgradesNode) {
            if (!item.isObject()) {
                continue;
            }
            String originalSentence = requireNonBlankText(
                    item, "original_sentence", "band8_upgrades[" + index + "].original_sentence"
            );
            String upgradedSentence = requireNonBlankText(
                    item, "upgraded_sentence", "band8_upgrades[" + index + "].upgraded_sentence"
            );
            List<String> improvements = readStringList(item.get("improvements"));
            items.add(new ParsedAiEvaluation.Band8UpgradeItem(originalSentence, upgradedSentence, improvements));
            index++;
        }
        return items;
    }

    private String normalizeCategory(String rawCategory) {
        String normalized = rawCategory.trim().toUpperCase(Locale.ROOT);
        if (VALID_CATEGORIES.contains(normalized)) {
            return normalized;
        }
        if (normalized.contains("LEX") || normalized.contains("VOCAB")) {
            return "VOCABULARY";
        }
        if (normalized.contains("COHER") || normalized.contains("COHES") || normalized.contains("ORG")) {
            return "COHERENCE";
        }
        if (normalized.contains("STRENGTH") || normalized.contains("GOOD")) {
            return "STRENGTH";
        }
        return "GRAMMAR";
    }

    private String normalizeCriterion(String rawCriterion, String fallbackCategory) {
        String normalized = rawCriterion.trim().toUpperCase(Locale.ROOT);
        if (VALID_CRITERIA.contains(normalized)) {
            return normalized;
        }
        return switch (fallbackCategory) {
            case "VOCABULARY" -> "LEXICAL_RESOURCE";
            case "COHERENCE" -> "COHERENCE_COHESION";
            case "STRENGTH" -> "TASK_RESPONSE";
            default -> "GRAMMATICAL_RANGE";
        };
    }

    private String requireNonBlankText(JsonNode node, String field) {
        return requireNonBlankText(node, field, field);
    }

    private String requireNonBlankText(JsonNode node, String field, String displayPath) {
        JsonNode child = node.get(field);
        if (child == null || !child.isTextual() || child.asText().isBlank()) {
            throw new AiEvaluationParseException("Missing required text field '" + displayPath + "'.");
        }
        return child.asText().trim();
    }

    private String getOptionalText(JsonNode node, String field) {
        JsonNode child = node.get(field);
        return (child != null && child.isTextual()) ? child.asText().trim() : "";
    }

    private List<String> readStringList(JsonNode arrayNode) {
        List<String> list = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode entry : arrayNode) {
                if (entry.isTextual() && !entry.asText().isBlank()) {
                    list.add(entry.asText().trim());
                }
            }
        }
        return list;
    }
}
