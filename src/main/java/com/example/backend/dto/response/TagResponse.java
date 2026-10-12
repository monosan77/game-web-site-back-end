package com.example.backend.dto.response;

import java.util.UUID;

public record TagResponse(UUID id, String name, String slug) {
}
