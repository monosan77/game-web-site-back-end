package com.example.backend.repository;

import com.example.backend.entity.Content;
import com.example.backend.entity.PlayHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Modifying;

public interface PlayHistoryRepository extends JpaRepository<PlayHistory, UUID> {

    Page<PlayHistory> findByUserId(UUID userId, Pageable pageable);

    @Query(value = """
            SELECT c.* FROM contents c
            JOIN (
                SELECT content_id, MAX(played_at) AS last_played
                FROM play_histories
                WHERE user_id = :userId
                GROUP BY content_id
            ) ph ON ph.content_id = c.id
            ORDER BY ph.last_played DESC
            """, nativeQuery = true)
    List<Content> findDistinctContentsByUserId(@Param("userId") UUID userId);

    /** 退会のとき */
    @Modifying
    @Query("DELETE FROM PlayHistory p WHERE p.user.id = :userId")
    int deleteAllByUserId(@Param("userId") UUID userId);
}
