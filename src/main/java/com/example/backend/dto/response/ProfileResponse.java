package com.example.backend.dto.response;

import java.util.List;
import java.util.UUID;

public record ProfileResponse(
        UUID id,
        String nickname,
        String iconUrl,
        String bio,
        List<ContentResponse> favoriteGames,
        List<ContentResponse> recentlyPlayedGames,
        List<MyRankingResponse> myRankings
) {
}
