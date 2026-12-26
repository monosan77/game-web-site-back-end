package com.example.backend.service;

import com.example.backend.dto.request.ProfileUpdateRequest;
import com.example.backend.dto.response.ContentResponse;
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
import com.example.backend.repository.RecommendedContentRepository;
import com.example.backend.repository.ScoreRepository;
import com.example.backend.repository.UserBestScoreProjection;
import com.example.backend.repository.UserRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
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
    private final RecommendedContentRepository recommendedContentRepository;
    private final ContentMapper contentMapper;
    private final NicknamePolicy nicknamePolicy;

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        // 一覧（GET /contents）と同じカードで表示するため、同じ形式（おすすめ判定込み）で返す
        Set<UUID> activeRecommendedIds = Set.copyOf(recommendedContentRepository.findActiveContentIds(OffsetDateTime.now()));
        Function<Content, ContentResponse> toResponse =
                content -> contentMapper.toResponse(content, activeRecommendedIds.contains(content.getId()));

        List<ContentResponse> favoriteGames = favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(favorite -> toResponse.apply(favorite.getContent()))
                .toList();

        List<ContentResponse> recentlyPlayedGames = playHistoryRepository.findDistinctContentsByUserId(userId).stream()
                .map(toResponse)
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
                    return new MyRankingResponse(toResponse.apply(content), bestScore.getBestScore(), rank);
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

        String nickname = request.nickname().strip();
        // 前と同じ名前のまま自己紹介だけ変えるときは確かめない（Google の名前など、前からの名前で保存できなくならないように）
        if (!nickname.equals(user.getNickname())) {
            nicknamePolicy.check(nickname);
        }
        user.setNickname(nickname);
        // 空文字は未設定（null）として保存する
        String bio = request.bio() == null || request.bio().isBlank() ? null : request.bio().strip();
        // 名前と同じく、前と同じ自己紹介のまま名前だけ変えるときは確かめない
        if (bio != null && !bio.equals(user.getBio())) {
            nicknamePolicy.checkBio(bio);
        }
        user.setBio(bio);
        userRepository.save(user);
    }
}
