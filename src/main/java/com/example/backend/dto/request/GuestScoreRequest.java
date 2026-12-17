package com.example.backend.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** ゲストのスコア登録。nickname は前後の空白を除いて1〜20文字（除くのは service） */
public record GuestScoreRequest(
        @NotNull @Min(0) Integer score,
        @NotNull UUID guestId,
        @NotBlank @Size(max = 40) String nickname
) {
}
