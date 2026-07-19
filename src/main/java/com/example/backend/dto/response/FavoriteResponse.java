package com.example.backend.dto.response;

import com.example.backend.enums.ContentType;
import java.util.UUID;

public record FavoriteResponse(UUID id, String slug, String title, String thumbnailUrl, ContentType type) {
}
