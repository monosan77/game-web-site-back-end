package com.example.backend.dto.response;

import java.util.List;
import java.util.UUID;

public record ProfileResponse(
        UUID id,
        String nickname,
        String iconUrl,
        String bio,
        List<ContentSummaryResponse> favoriteGames,
        List<ContentSummaryResponse> recentlyPlayedGames,
        List<MyRankingResponse> myRankings
) {
}
