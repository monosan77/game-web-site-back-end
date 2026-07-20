package com.example.backend.dto.response;

import java.util.UUID;

public record ContentSummaryResponse(UUID id, String slug, String title, String thumbnailUrl) {
}
