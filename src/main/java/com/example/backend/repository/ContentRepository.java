package com.example.backend.repository;

import com.example.backend.entity.Content;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContentRepository extends JpaRepository<Content, UUID>, JpaSpecificationExecutor<Content> {

    Optional<Content> findBySlug(String slug);

    @Modifying
    @Query("UPDATE Content c SET c.favoriteCount = c.favoriteCount + 1 WHERE c.id = :contentId")
    void incrementFavoriteCount(@Param("contentId") UUID contentId);

    @Modifying
    @Query("UPDATE Content c SET c.favoriteCount = c.favoriteCount - 1 WHERE c.id = :contentId")
    void decrementFavoriteCount(@Param("contentId") UUID contentId);

    @Modifying
    @Query("UPDATE Content c SET c.playCount = c.playCount + 1 WHERE c.id = :contentId")
    void incrementPlayCount(@Param("contentId") UUID contentId);
}
