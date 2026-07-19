package com.example.backend.repository;

import com.example.backend.entity.Score;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScoreRepository extends JpaRepository<Score, UUID> {

    @Query("SELECT MAX(s.score) FROM Score s WHERE s.user.id = :userId AND s.content.id = :contentId")
    Optional<Integer> findBestScore(@Param("userId") UUID userId, @Param("contentId") UUID contentId);

    @Query(value = """
            SELECT COUNT(*) FROM (
                SELECT user_id, MAX(score) AS best_score
                FROM scores
                WHERE content_id = :contentId
                GROUP BY user_id
            ) t
            WHERE t.best_score > :score
            """, nativeQuery = true)
    long countUsersWithBetterScore(@Param("contentId") UUID contentId, @Param("score") int score);
}
