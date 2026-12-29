package com.bandcraft.ai.prompt;

import com.bandcraft.ai.common.exception.ResourceNotFoundException;
import com.bandcraft.ai.prompt.dto.CreateCustomPromptRequest;
import com.bandcraft.ai.prompt.dto.PromptResponse;
import com.bandcraft.ai.prompt.dto.VocabHintDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PromptService {

    private static final Logger log = LoggerFactory.getLogger(PromptService.class);
    private static final TypeReference<List<VocabHintDto>> VOCAB_LIST_TYPE = new TypeReference<>() {};
    private static final BigDecimal DEFAULT_DIFFICULTY_BAND = new BigDecimal("7.5");

    private final WritingPromptRepository promptRepository;
    private final ObjectMapper objectMapper;

    public PromptService(WritingPromptRepository promptRepository, ObjectMapper objectMapper) {
        this.promptRepository = promptRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<PromptResponse> listPrompts(
            UUID currentUserId,
            String topic,
            String taskType,
            String questionType,
            String query
    ) {
        Specification<WritingPrompt> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Publicly published curated prompts OR the signed-in user's own custom prompts
            Predicate curatedPublished = cb.and(
                    cb.isFalse(root.get("custom")),
                    cb.isTrue(root.get("published"))
            );
            if (currentUserId != null) {
                Predicate ownCustom = cb.and(
                        cb.isTrue(root.get("custom")),
                        cb.equal(root.get("createdBy"), currentUserId)
                );
                predicates.add(cb.or(curatedPublished, ownCustom));
            } else {
                predicates.add(curatedPublished);
            }

            if (topic != null && !topic.isBlank() && !topic.trim().equalsIgnoreCase("all")) {
                predicates.add(cb.equal(
                        cb.lower(root.get("topicCategory")),
                        topic.trim().toLowerCase(Locale.ROOT)
                ));
            }

            if (taskType != null && !taskType.isBlank() && !taskType.trim().equalsIgnoreCase("all")) {
                Optional<TaskType> parsedTaskType = TaskType.fromString(taskType);
                if (parsedTaskType.isPresent()) {
                    predicates.add(cb.equal(root.get("taskType"), parsedTaskType.get()));
                } else {
                    predicates.add(cb.equal(
                            cb.lower(root.get("questionType")),
                            taskType.trim().toLowerCase(Locale.ROOT)
                    ));
                }
            }

            if (questionType != null && !questionType.isBlank() && !questionType.trim().equalsIgnoreCase("all")) {
                predicates.add(cb.equal(
                        cb.lower(root.get("questionType")),
                        questionType.trim().toLowerCase(Locale.ROOT)
                ));
            }

            if (query != null && !query.isBlank()) {
                String pattern = "%" + escapeLikePattern(query.trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("promptText")), pattern, '\\'),
                        cb.like(cb.lower(root.get("topicCategory")), pattern, '\\'),
                        cb.like(cb.lower(root.get("questionType")), pattern, '\\')
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Sort sort = Sort.by(
                Sort.Order.desc("custom"),
                Sort.Order.desc("createdAt"),
                Sort.Order.asc("slug")
        );

        return promptRepository.findAll(spec, sort).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PromptResponse getPromptById(UUID currentUserId, UUID promptId) {
        WritingPrompt prompt = findAccessiblePrompt(currentUserId, promptId);
        return toResponse(prompt);
    }

    @Transactional(readOnly = true)
    public WritingPrompt findAccessiblePrompt(UUID currentUserId, UUID promptId) {
        WritingPrompt prompt = promptRepository.findById(promptId)
                .orElseThrow(() -> new ResourceNotFoundException("Writing prompt not found."));

        if (prompt.isCustom()) {
            if (currentUserId == null || !currentUserId.equals(prompt.getCreatedBy())) {
                throw new AccessDeniedException("You do not have permission to access this custom prompt.");
            }
        } else if (!prompt.isPublished()) {
            throw new ResourceNotFoundException("Writing prompt not found.");
        }

        return prompt;
    }

    @Transactional
    public PromptResponse createCustomPrompt(UUID userId, CreateCustomPromptRequest request) {
        WritingPrompt prompt = new WritingPrompt();
        String trimmedTitle = request.title().trim();
        prompt.setTitle(trimmedTitle);
        prompt.setSlug(generateCustomSlug(trimmedTitle));
        prompt.setTaskType(request.taskType() != null ? request.taskType() : TaskType.IELTS_TASK_2);
        prompt.setTopicCategory(
                request.topicCategory() == null || request.topicCategory().isBlank()
                        ? "Society"
                        : request.topicCategory().trim()
        );
        prompt.setQuestionType(
                request.questionType() == null || request.questionType().isBlank()
                        ? "Opinion"
                        : request.questionType().trim()
        );
        prompt.setDifficultyBand(
                request.difficultyBand() != null ? request.difficultyBand() : DEFAULT_DIFFICULTY_BAND
        );
        prompt.setPromptText(request.promptText().trim());
        prompt.setVocabHintsJson(serializeVocabHints(request.vocabHints()));
        prompt.setCustom(true);
        prompt.setCreatedBy(userId);
        prompt.setPublished(true);

        WritingPrompt saved = promptRepository.saveAndFlush(prompt);
        return toResponse(saved);
    }

    public PromptResponse toResponse(WritingPrompt prompt) {
        return PromptResponse.from(prompt, parseVocabHints(prompt.getVocabHintsJson()));
    }

    private List<VocabHintDto> parseVocabHints(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, VOCAB_LIST_TYPE);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to parse vocab_hints_json; falling back to empty list", ex);
            return List.of();
        }
    }

    private String serializeVocabHints(List<VocabHintDto> hints) {
        List<VocabHintDto> safeHints = hints == null ? List.of() : hints;
        try {
            return objectMapper.writeValueAsString(safeHints);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Unable to serialize vocabulary hints.", ex);
        }
    }

    private String escapeLikePattern(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private String generateCustomSlug(String title) {
        String normalized = title.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (normalized.isEmpty()) {
            normalized = "prompt";
        }
        if (normalized.length() > 120) {
            normalized = normalized.substring(0, 120);
        }
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return "custom-" + normalized + "-" + suffix;
    }
}
