package com.example.backend.dto.response;

import java.util.List;

public record PlayHistoryListResponse(List<PlayHistoryResponse> history, PaginationResponse pagination) {
}
