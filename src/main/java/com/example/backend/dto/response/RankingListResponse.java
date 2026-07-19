package com.example.backend.dto.response;

import java.util.List;

public record RankingListResponse(List<RankingResponse> rankings, PaginationResponse pagination) {
}
