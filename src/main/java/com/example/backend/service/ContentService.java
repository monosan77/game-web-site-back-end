package com.example.backend.service;

import com.example.backend.dto.response.ContentDetailResponse;
import com.example.backend.dto.response.ContentListResponse;
import com.example.backend.dto.response.ContentResponse;
import com.example.backend.dto.response.PaginationResponse;
import com.example.backend.entity.Content;
import com.example.backend.enums.ContentType;
import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.mapper.ContentMapper;
import com.example.backend.repository.ContentRepository;
import com.example.backend.repository.ContentSpecifications;
import com.example.backend.repository.FavoriteRepository;
import com.example.backend.repository.RecommendedContentRepository;
import com.example.backend.repository.ScoreRepository;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ContentService {

    private final ContentRepository contentRepository;
    private final RecommendedContentRepository recommendedContentRepository;
    private final FavoriteRepository favoriteRepository;
    private final ScoreRepository scoreRepository;
    private final ContentMapper contentMapper;

    @Transactional(readOnly = true)
    public ContentListResponse getContents(
            ContentType type,
            String category,
            String keyword,
            String sort,
            Boolean recommend,
            int page,
            int size
    ) {
        List<UUID> activeRecommendedIds = recommendedContentRepository.findActiveContentIds(OffsetDateTime.now());

        // 下書きは一覧・検索に出さない（詳細は URL を直接開けば見られる）
        Specification<Content> spec = Specification.where(ContentSpecifications.isPublished())
                .and(ContentSpecifications.hasType(type))
                .and(ContentSpecifications.hasCategorySlug(category))
                .and(ContentSpecifications.keywordMatches(keyword));
        if (Boolean.TRUE.equals(recommend)) {
            spec = spec.and(ContentSpecifications.idIn(activeRecommendedIds));
        }

        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), size);
        Page<Content> result = Boolean.TRUE.equals(recommend) && sort == null
                ? findInRecommendedOrder(spec, activeRecommendedIds, pageable)
                : contentRepository.findAll(spec, PageRequest.of(pageable.getPageNumber(), size, resolveSort(sort)));

        List<ContentResponse> contents = result.getContent().stream()
                .map(content -> contentMapper.toResponse(content, activeRecommendedIds.contains(content.getId())))
                .toList();

        PaginationResponse pagination = new PaginationResponse(page, size, result.getTotalElements(), result.getTotalPages());
        return new ContentListResponse(contents, pagination);
    }

    /**
     * おすすめを優先度の順（recommendedIds の順）に並べて、ページの分を返す。
     * 優先度は別のテーブルにあり、コンテンツの並び替えでは使えないため、該当するものを全部取ってから並べる（おすすめは多くても数件）。
     */
    private Page<Content> findInRecommendedOrder(Specification<Content> spec, List<UUID> recommendedIds, Pageable pageable) {
        Map<UUID, Integer> order = new HashMap<>();
        for (UUID id : recommendedIds) {
            order.putIfAbsent(id, order.size());
        }
        List<Content> sorted = contentRepository.findAll(spec).stream()
                .sorted(Comparator.comparingInt(content -> order.getOrDefault(content.getId(), Integer.MAX_VALUE)))
                .toList();
        int from = (int) Math.min(pageable.getOffset(), sorted.size());
        int to = Math.min(from + pageable.getPageSize(), sorted.size());
        return new PageImpl<>(sorted.subList(from, to), pageable, sorted.size());
    }

    @Transactional(readOnly = true)
    public ContentDetailResponse getContentDetail(String slug, UUID userId) {
        Content content = contentRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        boolean isFavorite = false;
        Integer myBestScore = null;
        Integer myRank = null;

        if (userId != null) {
            isFavorite = favoriteRepository.existsByUserIdAndContentId(userId, content.getId());
            myBestScore = scoreRepository.findBestScore(userId, content.getId()).orElse(null);
            if (myBestScore != null) {
                myRank = (int) scoreRepository.countUsersWithBetterScore(content.getId(), myBestScore) + 1;
            }
        }

        return contentMapper.toDetailResponse(content, isFavorite, myBestScore, myRank);
    }

    @Transactional
    public void recordPlay(String slug) {
        Content content = contentRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        contentRepository.incrementPlayCount(content.getId());
    }

    // 同じ値のものが並ぶと順番が決まらず、ページ送りで重複・抜けが出るため、最後に slug で順番を決める
    private Sort resolveSort(String sort) {
        // 新着順は公開した日時で並べる（下書きの期間が長くても、公開したときに新着の先頭に出る）
        Sort primary = sort == null ? Sort.by(Sort.Direction.DESC, "publishedAt") : switch (sort) {
            case "popular" -> Sort.by(Sort.Direction.DESC, "playCount");
            case "title" -> Sort.by(Sort.Direction.ASC, "title");
            default -> Sort.by(Sort.Direction.DESC, "publishedAt");
        };
        return primary.and(Sort.by(Sort.Direction.ASC, "slug"));
    }
}
