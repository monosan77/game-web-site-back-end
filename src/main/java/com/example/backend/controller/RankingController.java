package com.example.backend.controller;

import com.example.backend.dto.request.GuestScoreRequest;
import com.example.backend.dto.request.ScoreRequest;
import com.example.backend.dto.response.RankingListResponse;
import com.example.backend.dto.response.ScoreResponse;
import com.example.backend.security.ClientIp;
import com.example.backend.security.UserPrincipal;
import com.example.backend.service.RankingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/contents/{slug}")
@RequiredArgsConstructor
public class RankingController {

    private final RankingService rankingService;

    @GetMapping("/ranking")
    public RankingListResponse getRanking(
            @PathVariable String slug,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int size
    ) {
        return rankingService.getRanking(slug, page, size);
    }

    @PostMapping("/scores")
    public ScoreResponse submitScore(
            @PathVariable String slug,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ScoreRequest request
    ) {
        return rankingService.submitScore(slug, principal.getId(), request.score());
    }

    /** ログインせずに名前を入れて登録する（認証不要） */
    @PostMapping("/guest-scores")
    public ScoreResponse submitGuestScore(
            @PathVariable String slug,
            @Valid @RequestBody GuestScoreRequest request,
            HttpServletRequest httpRequest
    ) {
        return rankingService.submitGuestScore(
                slug, request.guestId(), request.nickname(), request.score(), ClientIp.from(httpRequest));
    }
}
