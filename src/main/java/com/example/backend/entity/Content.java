package com.example.backend.entity;

import com.example.backend.enums.ContentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "contents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Content {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, unique = true)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContentType type;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "how_to_play", columnDefinition = "TEXT")
    private String howToPlay;

    /** よくある質問（登録した順）。値は R__contents.sql で決めるため、アプリからは書き込まない。ないときは null */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "faq", columnDefinition = "jsonb", insertable = false, updatable = false)
    private List<FaqItem> faq;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "content_tags",
            joinColumns = @JoinColumn(name = "content_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    @OrderBy("name ASC")
    @Builder.Default
    private List<Tag> tags = new ArrayList<>();

    @Column(name = "thumbnail_url")
    private String thumbnailUrl;

    /** ゲームのスコアの上限（これを超えるスコアは登録しない）。ツールは null。値は R__contents.sql で決める */
    @Column(name = "max_score")
    private Integer maxScore;

    @Column(name = "play_count", nullable = false)
    @Builder.Default
    private Integer playCount = 0;

    @Column(name = "favorite_count", nullable = false)
    @Builder.Default
    private Integer favoriteCount = 0;

    /**
     * 公開した日時。null なら下書き（一覧・検索に出さず、URL を直接開いたときだけ見られる）。
     * 値は R__contents.sql で決めるため、アプリからは書き込まない
     */
    @Column(name = "published_at", insertable = false, updatable = false)
    private OffsetDateTime publishedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /** 中身（説明・遊び方・よくある質問など）を変えた日時。プレイ回数・お気に入り数の増減（一括の UPDATE）では変わらない */
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
