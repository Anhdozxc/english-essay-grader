package com.bandcraft.ai.user.dto;

import com.bandcraft.ai.user.FeedbackLanguage;
import com.bandcraft.ai.user.validation.ValidTargetBand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateUserProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 150, message = "Full name must be at most 150 characters")
        String fullName,

        @Size(max = 50, message = "Current level must be at most 50 characters")
        String currentLevel,

        @NotNull(message = "Target band is required")
        @ValidTargetBand
        BigDecimal targetBand,

        LocalDate targetExamDate,

        @NotNull(message = "Feedback language is required")
        FeedbackLanguage feedbackLanguage
) {
}
