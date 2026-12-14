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
        /** よくある質問（ないときは空配列） */
        List<FaqResponse> faq,
        Integer playCount,
        Integer favoriteCount,
        OffsetDateTime createdAt,
        /** 公開した日時。下書きなら null */
        OffsetDateTime publishedAt,
        /** 中身を変えた日時（サイトマップの更新日に使う） */
        OffsetDateTime updatedAt,
        boolean isFavorite,
        Integer myBestScore,
        Integer myRank
) {
}
