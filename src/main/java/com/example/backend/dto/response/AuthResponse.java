package com.example.backend.dto.response;

import java.time.Instant;

public record AuthResponse(Instant accessTokenExpiresAt) {
}
