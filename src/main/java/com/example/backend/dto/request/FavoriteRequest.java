package com.example.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record FavoriteRequest(@NotNull UUID contentId) {
}
