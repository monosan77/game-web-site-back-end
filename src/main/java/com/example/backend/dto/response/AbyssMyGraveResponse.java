package com.example.backend.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

/** 自分の墓標の様子。takenByOwner は自分で取り戻したか */
public record AbyssMyGraveResponse(
        UUID id, int week, int floor, boolean hasLoot, String takenBy, boolean takenByOwner,
        OffsetDateTime takenAt) {
}
