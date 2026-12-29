package com.bandcraft.ai.essay.dto;

import com.bandcraft.ai.prompt.TaskType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateEssayRequest(
        UUID promptId,

        @Size(max = 255, message = "Title must not exceed 255 characters")
        String title,

        TaskType taskType,

        @Size(max = 3000, message = "Custom prompt text must not exceed 3000 characters")
        String customPromptText,

        @Size(max = 25000, message = "Draft content must not exceed 25000 characters")
        String draftContent,

        @Min(value = 0, message = "Time spent cannot be negative")
        @Max(value = 86400, message = "Time spent is out of range")
        Integer timeSpentSeconds
) {
}
