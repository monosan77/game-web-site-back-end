package com.example.backend.dto.abyss;

import java.util.List;

/** 墓標の遺品（金と武器） */
public record AbyssLoot(Integer gold, List<AbyssWeapon> weapons) {

    public static final AbyssLoot EMPTY = new AbyssLoot(0, List.of());

    public boolean isEmpty() {
        return (gold == null || gold <= 0) && (weapons == null || weapons.isEmpty());
    }
}
