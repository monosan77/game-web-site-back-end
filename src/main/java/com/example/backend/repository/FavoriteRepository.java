package com.example.backend.repository;

import com.example.backend.entity.Favorite;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FavoriteRepository extends JpaRepository<Favorite, UUID> {

    boolean existsByUserIdAndContentId(UUID userId, UUID contentId);

    @EntityGraph(attributePaths = "content")
    Page<Favorite> findByUserId(UUID userId, Pageable pageable);

    @EntityGraph(attributePaths = {"content", "content.category"})
    List<Favorite> findByUserIdOrderByCreatedAtDesc(UUID userId);

    @Modifying
    @Query("DELETE FROM Favorite f WHERE f.user.id = :userId AND f.content.id = :contentId")
    int deleteByUserIdAndContentId(@Param("userId") UUID userId, @Param("contentId") UUID contentId);

    /** 退会のとき、お気に入りにしていたコンテンツ（お気に入り数を減らすため） */
    @Query("SELECT f.content.id FROM Favorite f WHERE f.user.id = :userId")
    List<UUID> findContentIdsByUserId(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM Favorite f WHERE f.user.id = :userId")
    int deleteAllByUserId(@Param("userId") UUID userId);
}
