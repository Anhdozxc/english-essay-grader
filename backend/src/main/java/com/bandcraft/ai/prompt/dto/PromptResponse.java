package com.bandcraft.ai.prompt.dto;

import com.bandcraft.ai.prompt.TaskType;
import com.bandcraft.ai.prompt.WritingPrompt;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PromptResponse(
        UUID id,
        String slug,
        String title,
        TaskType taskType,
        String topicCategory,
        String questionType,
        BigDecimal difficultyBand,
        String promptText,
        List<VocabHintDto> vocabHints,
        boolean isCustom,
        Instant createdAt,
        Instant updatedAt
) {

    public static PromptResponse from(WritingPrompt prompt, List<VocabHintDto> vocabHints) {
        return new PromptResponse(
                prompt.getId(),
                prompt.getSlug(),
                prompt.getTitle(),
                prompt.getTaskType(),
                prompt.getTopicCategory(),
                prompt.getQuestionType(),
                prompt.getDifficultyBand(),
                prompt.getPromptText(),
                vocabHints == null ? List.of() : List.copyOf(vocabHints),
                prompt.isCustom(),
                prompt.getCreatedAt(),
                prompt.getUpdatedAt()
        );
    }
}
