package com.example.backend.repository;

import com.example.backend.entity.AbyssGrave;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AbyssGraveRepository extends JpaRepository<AbyssGrave, UUID> {

    /** その週・階の墓標を、自分の墓標 → 遺品が残っているもの → 新しいもの の順に並べる（playerId は null でもよい） */
    @Query("""
            SELECT g FROM AbyssGrave g
            WHERE g.week = :week AND g.floor = :floor
            ORDER BY CASE WHEN g.playerId = :playerId THEN 0 ELSE 1 END,
                     CASE WHEN g.hasLoot = true THEN 0 ELSE 1 END,
                     g.createdAt DESC
            """)
    List<AbyssGrave> findForFloor(
            @Param("week") int week, @Param("floor") int floor, @Param("playerId") UUID playerId, Pageable pageable);

    long countByWeekAndFloor(int week, int floor);

    List<AbyssGrave> findByPlayerIdOrderByCreatedAtDesc(UUID playerId);

    /**
     * 遺品が残っていれば、拾った冒険者のものにする（早い者勝ちを1回の更新で行う）。
     * ほかの人の墓標は minWeek 以降のものだけ。自分の墓標はいつのものでも拾える。更新した件数（0 か 1）を返す
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE abyss_graves
            SET taken_by = :playerId, taken_by_name = :name, taken_at = now(), has_loot = false
            WHERE id = :id AND has_loot = true AND (week >= :minWeek OR player_id = :playerId)
            """, nativeQuery = true)
    int take(@Param("id") UUID id, @Param("playerId") UUID playerId, @Param("name") String name,
            @Param("minWeek") int minWeek);

    @Modifying
    @Query("DELETE FROM AbyssGrave g WHERE g.week < :week")
    int deleteOlderThan(@Param("week") int week);
}
