package com.example.backend.dto.response;

import com.example.backend.enums.ContentType;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ContentResponse(
        UUID id,
        String slug,
        ContentType type,
        String title,
        String description,
        String thumbnailUrl,
        CategoryResponse category,
        Integer playCount,
        Integer favoriteCount,
        boolean recommended,
        OffsetDateTime createdAt
) {
}
