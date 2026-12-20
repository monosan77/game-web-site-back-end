package com.example.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 深淵の墓標の冒険者の名前。前後の空白を除いて1〜12文字（除くのは service） */
public record AbyssPlayerRequest(@NotBlank @Size(max = 40) String name) {
}
