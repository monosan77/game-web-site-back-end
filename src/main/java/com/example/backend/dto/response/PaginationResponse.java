package com.example.backend.dto.response;

public record PaginationResponse(int page, int size, long totalCount, int totalPages) {
}
