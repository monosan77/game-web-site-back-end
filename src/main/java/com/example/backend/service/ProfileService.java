package com.example.backend.service;

import com.example.backend.dto.request.ProfileUpdateRequest;
import com.example.backend.dto.response.ContentSummaryResponse;
import com.example.backend.dto.response.MyRankingResponse;
import com.example.backend.dto.response.ProfileResponse;
import com.example.backend.entity.Content;
import com.example.backend.entity.User;
import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.mapper.ContentMapper;
import com.example.backend.repository.ContentRepository;
import com.example.backend.repository.FavoriteRepository;
import com.example.backend.repository.PlayHistoryRepository;
import com.example.backend.repository.ScoreRepository;
import com.example.backend.repository.UserBestScoreProjection;
import com.example.backend.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final FavoriteRepository favoriteRepository;
    private final PlayHistoryRepository playHistoryRepository;
    private final ScoreRepository scoreRepository;
    private final ContentRepository contentRepository;
    private final ContentMapper contentMapper;

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        List<ContentSummaryResponse> favoriteGames = favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(favorite -> contentMapper.toSummaryResponse(favorite.getContent()))
                .toList();

        List<ContentSummaryResponse> recentlyPlayedGames = playHistoryRepository.findDistinctContentsByUserId(userId).stream()
                .map(contentMapper::toSummaryResponse)
                .toList();

        List<UserBestScoreProjection> bestScores = scoreRepository.findBestScoresByUser(userId);
        Map<UUID, Content> contentMap = contentRepository
                .findAllById(bestScores.stream().map(UserBestScoreProjection::getContentId).toList())
                .stream()
                .collect(Collectors.toMap(Content::getId, content -> content));

        List<MyRankingResponse> myRankings = bestScores.stream()
                .map(bestScore -> {
                    int rank = (int) scoreRepository.countUsersWithBetterScore(
                            bestScore.getContentId(), bestScore.getBestScore()) + 1;
                    Content content = contentMap.get(bestScore.getContentId());
                    return new MyRankingResponse(contentMapper.toSummaryResponse(content), bestScore.getBestScore(), rank);
                })
                .toList();

        return new ProfileResponse(
                user.getId(),
                user.getNickname(),
                user.getIconUrl(),
                user.getBio(),
                favoriteGames,
                recentlyPlayedGames,
                myRankings
        );
    }

    @Transactional
    public void updateProfile(UUID userId, ProfileUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        user.setNickname(request.nickname());
        user.setIconUrl(request.iconUrl());
        user.setBio(request.bio());
        userRepository.save(user);
    }
}
