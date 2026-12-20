package com.example.backend.dto.response;

import java.util.UUID;

/** 階の墓標の1つ。遺品の中身は拾うまで返さない。takenBy は拾った冒険者の名前（拾われていなければ null） */
public record AbyssGraveResponse(
        UUID id, String name, String message, String style, int x, int y, boolean own, boolean hasLoot,
        String takenBy) {
}
