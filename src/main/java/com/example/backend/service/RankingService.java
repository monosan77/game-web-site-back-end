package com.example.backend.service;

import com.example.backend.dto.response.PaginationResponse;
import com.example.backend.dto.response.RankingListResponse;
import com.example.backend.dto.response.RankingResponse;
import com.example.backend.dto.response.ScoreResponse;
import com.example.backend.entity.Content;
import com.example.backend.entity.Guest;
import com.example.backend.entity.PlayHistory;
import com.example.backend.entity.Score;
import com.example.backend.entity.User;
import com.example.backend.enums.ContentType;
import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.repository.ContentRepository;
import com.example.backend.repository.GuestRepository;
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
    private final GuestRepository guestRepository;
    private final NicknamePolicy nicknamePolicy;
    private final ScoreGuard scoreGuard;

    // ゲストの名前の長さ（前後の空白を除いて数える）
    private static final int GUEST_NICKNAME_MAX_LENGTH = 20;

    @Transactional
    public ScoreResponse submitScore(String slug, UUID userId, int score) {
        Content content = findGame(slug);
        scoreGuard.check(content, userId, score);
        scoreGuard.logIfSuspicious(content, "user:" + userId, score, findTopScore(content));

        User userRef = userRepository.getReferenceById(userId);

        // 0点はランキングに載せない（スコアは保存せず、遊んだ記録だけ残す）
        if (score > 0) {
            scoreRepository.save(Score.builder()
                    .user(userRef)
                    .content(content)
                    .score(score)
                    .build());
        }
        playHistoryRepository.save(PlayHistory.builder()
                .user(userRef)
                .content(content)
                .build());
        // プレイ回数はプレイ画面を開いたとき（ContentService.recordPlay）に数えるので、ここでは増やさない

        // ランキングに載っていない（0点しか出していない）ときは null
        Integer rank = scoreRepository.findBestScore(userId, content.getId())
                .map(best -> (int) scoreRepository.countUsersWithBetterScore(content.getId(), best) + 1)
                .orElse(null);
        return new ScoreResponse(rank);
    }

    /** ログインせずに名前を入れて登録する（doc-repo/03-api/api-design.md「ゲストのスコア登録」） */
    @Transactional
    public ScoreResponse submitGuestScore(
            String slug, UUID guestId, String rawNickname, int score, Optional<String> clientIp) {
        String nickname = rawNickname.strip();
        if (nickname.isEmpty() || nickname.codePointCount(0, nickname.length()) > GUEST_NICKNAME_MAX_LENGTH
                || nickname.codePoints().anyMatch(Character::isISOControl)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "名前は1〜20文字で入力してください");
        }
        nicknamePolicy.check(nickname);
        if (score <= 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "0点はランキングに登録できません");
        }
        Content content = findGame(slug);
        scoreGuard.checkGuest(content, guestId, clientIp, score);
        scoreGuard.logIfSuspicious(content, "guest:" + guestId, score, findTopScore(content));

        // 名前は最後に送られたものにする
        Guest guest = guestRepository.findById(guestId)
                .orElseGet(() -> Guest.builder().id(guestId).build());
        guest.setNickname(nickname);
        guest = guestRepository.save(guest);

        // プレイ回数・プレイ履歴には記録しない（プレイ回数はプレイ画面を開いたときに数える）
        scoreRepository.save(Score.builder()
                .guest(guest)
                .content(content)
                .score(score)
                .build());

        int bestScore = scoreRepository.findGuestBestScore(guestId, content.getId()).orElse(score);
        int rank = (int) scoreRepository.countUsersWithBetterScore(content.getId(), bestScore) + 1;
        return new ScoreResponse(rank);
    }

    private Content findGame(String slug) {
        Content content = contentRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (content.getType() != ContentType.GAME) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "ゲーム以外にはスコアを登録できません");
        }
        return content;
    }

    private Optional<Integer> findTopScore(Content content) {
        return scoreRepository.findRanking(content.getId(), 1, 0).stream()
                .findFirst()
                .map(RankingEntryProjection::getBestScore);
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
            rankings.add(new RankingResponse(rank++, entry.getBestScore(), entry.getNickname(), entry.getIconUrl(),
                    Boolean.TRUE.equals(entry.getIsGuest())));
        }

        PaginationResponse pagination = new PaginationResponse(page, size, totalCount, totalPages);
        return new RankingListResponse(rankings, pagination);
    }
}
