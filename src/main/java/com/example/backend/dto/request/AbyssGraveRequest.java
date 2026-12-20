package com.example.backend.dto.request;

import com.example.backend.dto.abyss.AbyssLoot;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** 深淵の墓標の墓標を建てる（doc-repo/03-api/api-design.md「墓標を建てる」） */
public record AbyssGraveRequest(
        @NotNull UUID playerId,
        @NotNull Integer week,
        @NotNull @Min(1) @Max(100) Integer floor,
        @NotNull @Min(0) @Max(767) Integer x,
        @NotNull @Min(0) @Max(575) Integer y,
        @Size(max = 60) String message,
        @Size(max = 20) String style,
        AbyssLoot loot
) {
}
