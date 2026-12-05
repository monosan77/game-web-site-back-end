package com.example.backend.service;

import com.example.backend.dto.response.PaginationResponse;
import com.example.backend.dto.response.RankingListResponse;
import com.example.backend.dto.response.RankingResponse;
import com.example.backend.dto.response.ScoreResponse;
import com.example.backend.entity.Content;
import com.example.backend.entity.PlayHistory;
import com.example.backend.entity.Score;
import com.example.backend.entity.User;
import com.example.backend.enums.ContentType;
import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.repository.ContentRepository;
import com.example.backend.repository.PlayHistoryRepository;
import com.example.backend.repository.RankingEntryProjection;
import com.example.backend.repository.ScoreRepository;
import com.example.backend.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RankingService {

    private final ContentRepository contentRepository;
    private final ScoreRepository scoreRepository;
    private final PlayHistoryRepository playHistoryRepository;
    private final UserRepository userRepository;
    private final ScoreGuard scoreGuard;

    @Transactional
    public ScoreResponse submitScore(String slug, UUID userId, int score) {
        Content content = contentRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        if (content.getType() != ContentType.GAME) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "ゲーム以外にはスコアを登録できません");
        }
        scoreGuard.check(content, userId, score);
        Optional<Integer> topScore = scoreRepository.findRanking(content.getId(), 1, 0).stream()
                .findFirst()
                .map(RankingEntryProjection::getBestScore);
        scoreGuard.logIfSuspicious(content, userId, score, topScore);

        User userRef = userRepository.getReferenceById(userId);

        scoreRepository.save(Score.builder()
                .user(userRef)
                .content(content)
                .score(score)
                .build());
        playHistoryRepository.save(PlayHistory.builder()
                .user(userRef)
                .content(content)
                .build());
        // プレイ回数はプレイ画面を開いたとき（ContentService.recordPlay）に数えるので、ここでは増やさない

        int bestScore = scoreRepository.findBestScore(userId, content.getId()).orElse(score);
        int rank = (int) scoreRepository.countUsersWithBetterScore(content.getId(), bestScore) + 1;

        return new ScoreResponse(rank);
    }

    @Transactional(readOnly = true)
    public RankingListResponse getRanking(String slug, int page, int size) {
        Content content = contentRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        int offset = Math.max(page - 1, 0) * size;
        List<RankingEntryProjection> entries = scoreRepository.findRanking(content.getId(), size, offset);
        long totalCount = scoreRepository.countDistinctUsers(content.getId());
        int totalPages = (int) Math.ceil((double) totalCount / size);

        List<RankingResponse> rankings = new ArrayList<>();
        int rank = offset + 1;
        for (RankingEntryProjection entry : entries) {
            rankings.add(new RankingResponse(rank++, entry.getBestScore(), entry.getNickname(), entry.getIconUrl()));
        }

        PaginationResponse pagination = new PaginationResponse(page, size, totalCount, totalPages);
        return new RankingListResponse(rankings, pagination);
    }
}
