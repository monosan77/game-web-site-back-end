package com.example.backend.repository;

import com.example.backend.entity.Favorite;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FavoriteRepository extends JpaRepository<Favorite, UUID> {

    Optional<Favorite> findByUserIdAndContentId(UUID userId, UUID contentId);

    boolean existsByUserIdAndContentId(UUID userId, UUID contentId);

    Page<Favorite> findByUserId(UUID userId, Pageable pageable);

    List<Favorite> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
