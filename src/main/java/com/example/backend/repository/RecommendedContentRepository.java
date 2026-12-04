package com.example.backend.repository;

import com.example.backend.entity.RecommendedContent;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecommendedContentRepository extends JpaRepository<RecommendedContent, UUID> {

    /** 今おすすめにしているコンテンツの ID。優先度の高い順（同じなら、あとからおすすめにした順） */
    @Query("""
            SELECT rc.content.id FROM RecommendedContent rc
            WHERE rc.startAt <= :now AND (rc.endAt IS NULL OR rc.endAt >= :now)
            ORDER BY rc.priority DESC, rc.startAt DESC, rc.createdAt DESC
            """)
    List<UUID> findActiveContentIds(@Param("now") OffsetDateTime now);
}
