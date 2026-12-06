package com.example.backend.dto.response;

import com.example.backend.enums.ContentType;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ContentDetailResponse(
        UUID id,
        String slug,
        ContentType type,
        String title,
        String description,
        String howToPlay,
        String thumbnailUrl,
        CategoryResponse category,
        List<TagResponse> tags,
        Integer playCount,
        Integer favoriteCount,
        OffsetDateTime createdAt,
        /** 公開した日時。下書きなら null */
        OffsetDateTime publishedAt,
        boolean isFavorite,
        Integer myBestScore,
        Integer myRank
) {
}
