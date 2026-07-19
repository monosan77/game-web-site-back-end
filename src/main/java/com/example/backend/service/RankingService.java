package com.example.backend.service;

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
import com.example.backend.repository.ScoreRepository;
import com.example.backend.repository.UserRepository;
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

    @Transactional
    public ScoreResponse submitScore(String slug, UUID userId, int score) {
        Content content = contentRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        if (content.getType() != ContentType.GAME) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "ゲーム以外にはスコアを登録できません");
        }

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
        contentRepository.incrementPlayCount(content.getId());

        int bestScore = scoreRepository.findBestScore(userId, content.getId()).orElse(score);
        int rank = (int) scoreRepository.countUsersWithBetterScore(content.getId(), bestScore) + 1;

        return new ScoreResponse(rank);
    }
}
