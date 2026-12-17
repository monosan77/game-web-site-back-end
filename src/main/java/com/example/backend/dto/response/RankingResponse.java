package com.example.backend.dto.response;

public record RankingResponse(int rank, int score, String nickname, String iconUrl, boolean isGuest) {
}
