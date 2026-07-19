package com.example.backend.dto.response;

import java.util.List;

public record FavoriteListResponse(List<FavoriteResponse> favorites, PaginationResponse pagination) {
}
