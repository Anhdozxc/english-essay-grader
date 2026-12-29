package com.bandcraft.ai.auth.dto;

import com.bandcraft.ai.user.dto.UserProfileResponse;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UserProfileResponse user
) {

    public static AuthResponse bearer(String accessToken, long expiresIn, UserProfileResponse user) {
        return new AuthResponse(accessToken, "Bearer", expiresIn, user);
    }
}
