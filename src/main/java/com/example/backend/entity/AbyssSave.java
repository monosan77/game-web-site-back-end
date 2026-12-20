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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** ログインしたユーザーの深淵の墓標の進み具合。data は front-end の進み具合の JSON で、中身は見ない */
@Entity
@Table(name = "abyss_saves")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AbyssSave {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String data;

    // 保存するたびに1増える。ほかの PC で先に保存されていないかを確かめるのに使う
    @Column(nullable = false)
    private Integer revision;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
