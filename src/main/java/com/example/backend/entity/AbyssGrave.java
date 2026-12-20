package com.example.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * 深淵の墓標の墓標。name は建てたときの冒険者の名前を写したもの。
 * loot は遺品の JSON（{"gold": 0, "weapons": [...]}）で、拾われると takenBy などが入り hasLoot が false になる
 */
@Entity
@Table(name = "abyss_graves")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AbyssGrave {

    @Id
    private UUID id;

    @Column(name = "player_id", nullable = false)
    private UUID playerId;

    @Column(nullable = false)
    private Integer week;

    @Column(nullable = false)
    private Integer floor;

    @Column(nullable = false)
    private Integer x;

    @Column(nullable = false)
    private Integer y;

    @Column(nullable = false, length = 12)
    private String name;

    @Column(nullable = false, length = 60)
    private String message;

    @Column(nullable = false, length = 20)
    private String style;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String loot;

    @Column(name = "has_loot", nullable = false)
    private Boolean hasLoot;

    @Column(name = "taken_by")
    private UUID takenBy;

    @Column(name = "taken_by_name", length = 12)
    private String takenByName;

    @Column(name = "taken_at")
    private OffsetDateTime takenAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
