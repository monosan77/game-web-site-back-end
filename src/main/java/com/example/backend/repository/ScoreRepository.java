package com.example.backend.repository;

import com.example.backend.entity.Score;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Modifying;

public interface ScoreRepository extends JpaRepository<Score, UUID> {

    @Query("SELECT MAX(s.score) FROM Score s WHERE s.user.id = :userId AND s.content.id = :contentId")
    Optional<Integer> findBestScore(@Param("userId") UUID userId, @Param("contentId") UUID contentId);

    @Query("SELECT MAX(s.score) FROM Score s WHERE s.guest.id = :guestId AND s.content.id = :contentId")
    Optional<Integer> findGuestBestScore(@Param("guestId") UUID guestId, @Param("contentId") UUID contentId);

    // ランキングはユーザーとゲストを同じ表に並べる。COALESCE(user_id, guest_id) を1人とする
    @Query(value = """
            SELECT COUNT(*) FROM (
                SELECT MAX(score) AS best_score
                FROM scores
                WHERE content_id = :contentId
                GROUP BY COALESCE(user_id, guest_id)
            ) t
            WHERE t.best_score > :score
            """, nativeQuery = true)
    long countUsersWithBetterScore(@Param("contentId") UUID contentId, @Param("score") int score);

    @Query(value = """
            SELECT COALESCE(u.nickname, g.nickname) AS nickname, u.icon_url AS iconUrl,
                   best.best_score AS bestScore, (best.guest_id IS NOT NULL) AS isGuest
            FROM (
                SELECT user_id, guest_id, MAX(score) AS best_score
                FROM scores
                WHERE content_id = :contentId
                GROUP BY user_id, guest_id
            ) best
            LEFT JOIN users u ON u.id = best.user_id
            LEFT JOIN guests g ON g.id = best.guest_id
            ORDER BY best.best_score DESC, COALESCE(best.user_id, best.guest_id)
            LIMIT :limit OFFSET :offset
            """, nativeQuery = true)
    List<RankingEntryProjection> findRanking(
            @Param("contentId") UUID contentId,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Query(value = "SELECT COUNT(DISTINCT COALESCE(user_id, guest_id)) FROM scores WHERE content_id = :contentId", nativeQuery = true)
    long countDistinctUsers(@Param("contentId") UUID contentId);

    @Query("SELECT s.content.id AS contentId, MAX(s.score) AS bestScore FROM Score s WHERE s.user.id = :userId GROUP BY s.content.id")
    List<UserBestScoreProjection> findBestScoresByUser(@Param("userId") UUID userId);

    /** 退会のとき */
    @Modifying
    @Query("DELETE FROM Score s WHERE s.user.id = :userId")
    int deleteAllByUserId(@Param("userId") UUID userId);
}
