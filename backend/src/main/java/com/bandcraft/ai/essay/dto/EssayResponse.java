package com.bandcraft.ai.essay.dto;

import com.bandcraft.ai.essay.Essay;
import com.bandcraft.ai.essay.EssayStatus;
import com.bandcraft.ai.prompt.TaskType;
import com.bandcraft.ai.prompt.dto.PromptResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record EssayResponse(
        UUID id,
        UUID userId,
        UUID promptId,
        String title,
        TaskType taskType,
        String customPromptText,
        String draftContent,
        int wordCount,
        int timeSpentSeconds,
        int latestVersionNo,
        BigDecimal latestOverallBand,
        EssayStatus status,
        PromptResponse prompt,
        Instant createdAt,
        Instant updatedAt
) {

    public static EssayResponse from(Essay essay, PromptResponse prompt) {
        return new EssayResponse(
                essay.getId(),
                essay.getUserId(),
                essay.getPromptId(),
                essay.getTitle(),
                essay.getTaskType(),
                essay.getCustomPromptText(),
                essay.getDraftContent(),
                essay.getWordCount(),
                essay.getTimeSpentSeconds(),
                essay.getLatestVersionNo(),
                essay.getLatestOverallBand(),
                essay.getStatus(),
                prompt,
                essay.getCreatedAt(),
                essay.getUpdatedAt()
        );
    }
}
