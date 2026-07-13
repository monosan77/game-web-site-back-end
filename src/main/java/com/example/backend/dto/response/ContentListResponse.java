package com.example.backend.dto.response;

import java.util.List;

public record ContentListResponse(List<ContentResponse> contents, PaginationResponse pagination) {
}
