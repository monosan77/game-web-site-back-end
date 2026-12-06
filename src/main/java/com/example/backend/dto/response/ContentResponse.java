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
        OffsetDateTime createdAt,
        /** 公開した日時。一覧では null にならない（下書きは出さない）。プロフィールのお気に入り・遊んだものでは、下書きなら null */
        OffsetDateTime publishedAt
) {
}
