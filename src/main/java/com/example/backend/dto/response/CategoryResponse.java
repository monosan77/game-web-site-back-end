package com.example.backend.dto.response;

import java.util.UUID;

public record CategoryResponse(UUID id, String name, String slug) {
}
