package com.example.backend.dto.response;

import java.util.UUID;

/** 建てた墓標。lootAccepted が false なら、遺品がありえる範囲から外れていたので外して建てた */
public record AbyssGraveCreatedResponse(UUID id, boolean lootAccepted) {
}
