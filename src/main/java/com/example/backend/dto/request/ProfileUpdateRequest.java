package com.example.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// アイコンは画像アップロードAPIの実装時に別途変更できるようにする（任意URLを受け付けないため、ここでは扱わない）
public record ProfileUpdateRequest(
        @NotBlank @Size(max = 50) String nickname,
        @Size(max = 500) String bio
) {
}
