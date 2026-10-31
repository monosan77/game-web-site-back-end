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
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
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

        Specification<Content> spec = Specification.where(ContentSpecifications.hasType(type))
                .and(ContentSpecifications.hasCategorySlug(category))
                .and(ContentSpecifications.keywordMatches(keyword));
        if (Boolean.TRUE.equals(recommend)) {
            spec = spec.and(ContentSpecifications.idIn(activeRecommendedIds));
        }

        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), size, resolveSort(sort));
        Page<Content> result = contentRepository.findAll(spec, pageable);

        List<ContentResponse> contents = result.getContent().stream()
                .map(content -> contentMapper.toResponse(content, activeRecommendedIds.contains(content.getId())))
                .toList();

        PaginationResponse pagination = new PaginationResponse(page, size, result.getTotalElements(), result.getTotalPages());
        return new ContentListResponse(contents, pagination);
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

    private Sort resolveSort(String sort) {
        if (sort == null) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        return switch (sort) {
            case "popular" -> Sort.by(Sort.Direction.DESC, "playCount");
            case "title" -> Sort.by(Sort.Direction.ASC, "title");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }
}
