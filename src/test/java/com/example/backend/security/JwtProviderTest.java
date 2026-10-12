package com.example.backend.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtProviderTest {

    private final JwtProvider jwtProvider = new JwtProvider(
            new JwtProperties("test-secret-key-please-change-me-0123456789", 900000, 604800000, false));

    @Test
    void accessToken_isValidOnlyAsAccessToken() {
        UUID userId = UUID.randomUUID();
        String token = jwtProvider.generateAccessToken(userId);

        assertThat(jwtProvider.isValidAccessToken(token)).isTrue();
        assertThat(jwtProvider.isValidRefreshToken(token)).isFalse();
        assertThat(jwtProvider.getUserId(token)).isEqualTo(userId);
    }

    @Test
    void refreshToken_isValidOnlyAsRefreshToken() {
        String token = jwtProvider.generateRefreshToken(UUID.randomUUID());

        assertThat(jwtProvider.isValidRefreshToken(token)).isTrue();
        assertThat(jwtProvider.isValidAccessToken(token)).isFalse();
    }

    @Test
    void tokensIssuedAtSameTime_areUnique() {
        UUID userId = UUID.randomUUID();

        assertThat(jwtProvider.generateRefreshToken(userId)).isNotEqualTo(jwtProvider.generateRefreshToken(userId));
    }

    @Test
    void invalidToken_isRejected() {
        assertThat(jwtProvider.isValidAccessToken("invalid")).isFalse();
        assertThat(jwtProvider.isValidRefreshToken("invalid")).isFalse();
    }
}
