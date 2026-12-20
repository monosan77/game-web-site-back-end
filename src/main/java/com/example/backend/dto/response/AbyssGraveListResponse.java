package com.example.backend.dto.response;

import java.util.List;

/** 階の墓標（9個まで）と、選ばれなかった墓標の数（飾りの墓石として出す） */
public record AbyssGraveListResponse(List<AbyssGraveResponse> graves, long stones) {
}
