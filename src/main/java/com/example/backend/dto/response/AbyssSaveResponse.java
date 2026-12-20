package com.example.backend.dto.response;

import java.time.OffsetDateTime;
import tools.jackson.databind.JsonNode;

public record AbyssSaveResponse(JsonNode data, int revision, OffsetDateTime updatedAt) {
}
