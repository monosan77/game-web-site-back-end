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
import org.hibernate.annotations.UpdateTimestamp;

/**
 * 深淵の墓標の冒険者（墓標を建てる・拾う人）。id は front-end がブラウザで作った UUID。
 * name が null なら「名もなき冒険者」として墓標に出す
 */
@Entity
@Table(name = "abyss_players")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AbyssPlayer {

    @Id
    private UUID id;

    @Column(length = 12)
    private String name;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
