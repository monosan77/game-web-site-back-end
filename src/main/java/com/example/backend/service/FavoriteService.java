package com.example.backend.service;

import com.example.backend.dto.response.FavoriteListResponse;
import com.example.backend.dto.response.FavoriteResponse;
import com.example.backend.dto.response.PaginationResponse;
import com.example.backend.entity.Content;
import com.example.backend.entity.Favorite;
import com.example.backend.entity.User;
import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.mapper.ContentMapper;
import com.example.backend.repository.ContentRepository;
import com.example.backend.repository.FavoriteRepository;
import com.example.backend.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final ContentRepository contentRepository;
    private final UserRepository userRepository;
    private final ContentMapper contentMapper;

    @Transactional(readOnly = true)
    public FavoriteListResponse getFavorites(UUID userId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Favorite> result = favoriteRepository.findByUserId(userId, pageable);

        List<FavoriteResponse> favorites = result.getContent().stream()
                .map(favorite -> contentMapper.toFavoriteResponse(favorite.getContent()))
                .toList();

        PaginationResponse pagination = new PaginationResponse(page, size, result.getTotalElements(), result.getTotalPages());
        return new FavoriteListResponse(favorites, pagination);
    }

    @Transactional
    public void addFavorite(UUID userId, UUID contentId) {
        if (favoriteRepository.existsByUserIdAndContentId(userId, contentId)) {
            throw new BusinessException(ErrorCode.ALREADY_EXISTS, "既にお気に入り登録されています");
        }
        Content content = contentRepository.findById(contentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        User userRef = userRepository.getReferenceById(userId);

        try {
            // 同時リクエストで exists チェックをすり抜けた場合もユニーク制約違反として 409 を返すため、ここで flush する
            favoriteRepository.saveAndFlush(Favorite.builder()
                    .user(userRef)
                    .content(content)
                    .build());
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.ALREADY_EXISTS, "既にお気に入り登録されています");
        }
        contentRepository.incrementFavoriteCount(contentId);
    }

    @Transactional
    public void removeFavorite(UUID userId, UUID contentId) {
        // 削除件数で判定し、同時に解除された場合も favoriteCount を二重に減らさない
        if (favoriteRepository.deleteByUserIdAndContentId(userId, contentId) == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        contentRepository.decrementFavoriteCount(contentId);
    }
}
