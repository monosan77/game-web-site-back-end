package com.example.backend.dto.response;

import com.example.backend.enums.ContentType;
import java.util.UUID;

public record ContentResponse(
        UUID id,
        String slug,
        ContentType type,
        String title,
        String thumbnailUrl,
        CategoryResponse category,
        Integer playCount,
        Integer favoriteCount,
        boolean recommended
) {
}
