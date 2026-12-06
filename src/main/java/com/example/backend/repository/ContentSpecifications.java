package com.example.backend.repository;

import com.example.backend.entity.Content;
import com.example.backend.entity.Tag;
import com.example.backend.enums.ContentType;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class ContentSpecifications {

    private ContentSpecifications() {
    }

    /** 公開しているもの（下書きを除く） */
    public static Specification<Content> isPublished() {
        return (root, query, cb) -> cb.isNotNull(root.get("publishedAt"));
    }

    public static Specification<Content> hasType(ContentType type) {
        return (root, query, cb) -> type == null ? null : cb.equal(root.get("type"), type);
    }

    public static Specification<Content> hasCategorySlug(String slug) {
        return (root, query, cb) -> slug == null ? null : cb.equal(root.get("category").get("slug"), slug);
    }

    // タイトルまたはタグ名に keyword を含むコンテンツ（大文字小文字を区別しない）
    // タグは多対多のため JOIN ではなくサブクエリで判定し、結果の重複とページングのずれを防ぐ
    public static Specification<Content> keywordMatches(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.isBlank()) {
                return null;
            }
            String pattern = "%" + keyword.toLowerCase() + "%";

            Subquery<UUID> taggedContentIds = query.subquery(UUID.class);
            Root<Content> tagged = taggedContentIds.from(Content.class);
            Join<Content, Tag> tag = tagged.join("tags");
            taggedContentIds.select(tagged.get("id"))
                    .where(cb.like(cb.lower(tag.get("name")), pattern));

            return cb.or(
                    cb.like(cb.lower(root.get("title")), pattern),
                    root.get("id").in(taggedContentIds));
        };
    }

    public static Specification<Content> idIn(Collection<UUID> ids) {
        return (root, query, cb) -> ids == null ? null : root.get("id").in(ids);
    }
}
