package com.bandcraft.ai.prompt.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VocabHintDto(
        @NotBlank(message = "Vocabulary phrase is required")
        @Size(max = 120, message = "Vocabulary phrase must not exceed 120 characters")
        String phrase,

        @NotBlank(message = "Vocabulary meaning is required")
        @Size(max = 255, message = "Vocabulary meaning must not exceed 255 characters")
        String meaning
) {
}
