package com.example.backend.dto.response;

public record MyRankingResponse(ContentSummaryResponse content, int bestScore, int rank) {
}
