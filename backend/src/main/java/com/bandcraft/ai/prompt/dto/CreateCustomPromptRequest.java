package com.bandcraft.ai.prompt.dto;

import com.bandcraft.ai.prompt.TaskType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record CreateCustomPromptRequest(
        @NotBlank(message = "Prompt title is required")
        @Size(min = 3, max = 255, message = "Title must be between 3 and 255 characters")
        String title,

        TaskType taskType,

        @Size(max = 100, message = "Topic category must not exceed 100 characters")
        String topicCategory,

        @Size(max = 40, message = "Question type must not exceed 40 characters")
        String questionType,

        @DecimalMin(value = "4.0", message = "Difficulty band must be at least 4.0")
        @DecimalMax(value = "9.0", message = "Difficulty band must not exceed 9.0")
        BigDecimal difficultyBand,

        @NotBlank(message = "Prompt text is required")
        @Size(min = 10, max = 3000, message = "Prompt text must be between 10 and 3000 characters")
        String promptText,

        @Valid
        @Size(max = 8, message = "At most 8 vocabulary hints are allowed")
        List<VocabHintDto> vocabHints
) {
}
