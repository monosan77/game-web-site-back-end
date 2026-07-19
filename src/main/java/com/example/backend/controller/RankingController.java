package com.example.backend.controller;

import com.example.backend.dto.request.ScoreRequest;
import com.example.backend.dto.response.ScoreResponse;
import com.example.backend.security.UserPrincipal;
import com.example.backend.service.RankingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/contents/{slug}/scores")
@RequiredArgsConstructor
public class RankingController {

    private final RankingService rankingService;

    @PostMapping
    public ScoreResponse submitScore(
            @PathVariable String slug,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ScoreRequest request
    ) {
        return rankingService.submitScore(slug, principal.getId(), request.score());
    }
}
