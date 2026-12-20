package com.example.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** 深淵の墓標の遺品を拾う */
public record AbyssTakeRequest(@NotNull UUID playerId) {
}
