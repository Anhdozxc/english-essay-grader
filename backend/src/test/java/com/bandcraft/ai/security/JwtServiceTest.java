package com.bandcraft.ai.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bandcraft.ai.user.User;
import com.bandcraft.ai.user.UserRole;
import io.jsonwebtoken.Claims;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String TEST_SECRET =
            "unit-test-secret-key-for-hs256-jwt-signing-at-least-32-bytes";

    @Test
    @DisplayName("Rejects JWT secret shorter than 32 bytes (256 bits)")
    void shouldRejectShortJwtSecret() {
        assertThatThrownBy(() -> new JwtService("too-short-secret", 3600_000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    @DisplayName("Generates and validates HS256 JWT with subject, uid, and role claims")
    void shouldGenerateAndParseValidAccessToken() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600_000L);
        User user = new User();
        UUID userId = UUID.randomUUID();
        user.setId(userId);
        user.setEmail("student@bandcraft.ai");
        user.setRole(UserRole.USER);

        String token = jwtService.generateAccessToken(user);
        Optional<Claims> claims = jwtService.parseValidClaims(token);

        assertThat(claims).isPresent();
        assertThat(claims.get().getSubject()).isEqualTo("student@bandcraft.ai");
        assertThat(claims.get().get("uid", String.class)).isEqualTo(userId.toString());
        assertThat(claims.get().get("role", String.class)).isEqualTo("USER");
    }

    @Test
    @DisplayName("Returns empty claims when token is expired or signed with a different key")
    void shouldRejectExpiredOrWrongKeyToken() {
        JwtService expiredJwtService = new JwtService(TEST_SECRET, -1000L);
        JwtService otherKeyService = new JwtService(
                "different-secret-key-at-least-32-bytes-long-for-verification",
                3600_000L
        );
        JwtService validService = new JwtService(TEST_SECRET, 3600_000L);

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("student@bandcraft.ai");
        user.setRole(UserRole.USER);

        String expiredToken = expiredJwtService.generateAccessToken(user);
        String otherKeyToken = otherKeyService.generateAccessToken(user);

        assertThat(validService.parseValidClaims(expiredToken)).isEmpty();
        assertThat(validService.parseValidClaims(otherKeyToken)).isEmpty();
        assertThat(validService.parseValidClaims("not.a.jwt")).isEmpty();
        assertThat(validService.parseValidClaims("")).isEmpty();
    }
}
