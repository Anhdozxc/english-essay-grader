package com.bandcraft.ai.user.dto;

import com.bandcraft.ai.user.FeedbackLanguage;
import com.bandcraft.ai.user.PlanType;
import com.bandcraft.ai.user.User;
import com.bandcraft.ai.user.UserRole;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String email,
        String fullName,
        UserRole role,
        PlanType planType,
        String currentLevel,
        BigDecimal targetBand,
        LocalDate targetExamDate,
        FeedbackLanguage feedbackLanguage,
        int creditBalance,
        int dailyCreditsUsed,
        Integer dailyCreditsLimit,
        Integer dailyCreditsRemaining,
        Instant createdAt,
        Instant updatedAt
) {

    public static UserProfileResponse from(User user) {
        Integer dailyLimit = user.getPlanType() == PlanType.FREE
                ? User.FREE_DAILY_CREDITS_LIMIT
                : null;
        Integer dailyRemaining = dailyLimit == null
                ? null
                : Math.max(0, dailyLimit - user.getDailyCreditsUsed());

        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getPlanType(),
                user.getCurrentLevel(),
                user.getTargetBand(),
                user.getTargetExamDate(),
                user.getFeedbackLanguage(),
                user.getCreditBalance(),
                user.getDailyCreditsUsed(),
                dailyLimit,
                dailyRemaining,
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
