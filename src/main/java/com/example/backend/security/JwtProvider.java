package com.example.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtProvider {

    // Access/Refresh Tokenは同じ鍵で署名するため、種別を検証して取り違えを防ぐ
    private static final String TOKEN_TYPE_CLAIM = "typ";
    private static final String ACCESS_TOKEN_TYPE = "access";
    private static final String REFRESH_TOKEN_TYPE = "refresh";

    private final JwtProperties jwtProperties;

    public String generateAccessToken(UUID userId) {
        return generateToken(userId, ACCESS_TOKEN_TYPE, jwtProperties.accessTokenExpiration());
    }

    public String generateRefreshToken(UUID userId) {
        return generateToken(userId, REFRESH_TOKEN_TYPE, jwtProperties.refreshTokenExpiration());
    }

    public UUID getUserId(String token) {
        return UUID.fromString(parseClaims(token).getSubject());
    }

    public boolean isValidAccessToken(String token) {
        return isValid(token, ACCESS_TOKEN_TYPE);
    }

    public boolean isValidRefreshToken(String token) {
        return isValid(token, REFRESH_TOKEN_TYPE);
    }

    private boolean isValid(String token, String expectedType) {
        try {
            return expectedType.equals(parseClaims(token).get(TOKEN_TYPE_CLAIM, String.class));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private String generateToken(UUID userId, String tokenType, long expirationMillis) {
        Instant now = Instant.now();
        return Jwts.builder()
                // 同一秒内に発行しても値が重複しないよう（refresh_tokens.token_hash はユニーク）一意なIDを付与する
                .id(UUID.randomUUID().toString())
                .subject(userId.toString())
                .claim(TOKEN_TYPE_CLAIM, tokenType)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMillis)))
                .signWith(secretKey())
                .compact();
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey secretKey() {
        return Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
    }
}
