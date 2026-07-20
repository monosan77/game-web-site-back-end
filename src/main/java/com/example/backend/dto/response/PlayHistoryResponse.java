package com.example.backend.dto.response;

import java.time.OffsetDateTime;

public record PlayHistoryResponse(ContentSummaryResponse content, OffsetDateTime playedAt) {
}
