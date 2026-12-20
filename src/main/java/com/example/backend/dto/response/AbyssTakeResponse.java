package com.example.backend.dto.response;

import com.example.backend.dto.abyss.AbyssWeapon;
import java.util.List;

/** 拾った遺品。own は自分の墓標だったか */
public record AbyssTakeResponse(int gold, List<AbyssWeapon> weapons, boolean own) {
}
