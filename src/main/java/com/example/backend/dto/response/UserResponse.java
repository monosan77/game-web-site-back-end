package com.example.backend.dto.response;

import com.example.backend.enums.AuthProvider;
import java.util.UUID;

public record UserResponse(UUID id, String nickname, String iconUrl, AuthProvider provider) {
}
