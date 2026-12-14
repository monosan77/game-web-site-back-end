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
        OffsetDateTime publishedAt,
        /** 中身（説明・遊び方・よくある質問など）を変えた日時。プレイ回数・お気に入り数では変わらない。サイトマップの更新日に使う */
        OffsetDateTime updatedAt
) {
}
