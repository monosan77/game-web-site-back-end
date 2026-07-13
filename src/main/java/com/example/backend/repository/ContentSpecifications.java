package com.example.backend.repository;

import com.example.backend.entity.Content;
import com.example.backend.enums.ContentType;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class ContentSpecifications {

    private ContentSpecifications() {
    }

    public static Specification<Content> hasType(ContentType type) {
        return (root, query, cb) -> type == null ? null : cb.equal(root.get("type"), type);
    }

    public static Specification<Content> hasCategorySlug(String slug) {
        return (root, query, cb) -> slug == null ? null : cb.equal(root.get("category").get("slug"), slug);
    }

    public static Specification<Content> titleContains(String keyword) {
        return (root, query, cb) -> keyword == null
                ? null
                : cb.like(cb.lower(root.get("title")), "%" + keyword.toLowerCase() + "%");
    }

    public static Specification<Content> idIn(Collection<UUID> ids) {
        return (root, query, cb) -> ids == null ? null : root.get("id").in(ids);
    }
}
