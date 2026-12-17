package com.example.backend.dto.response;

/** rank はベストスコアでの順位。ランキングに載っていない（0点しか出していない）ときは null */
public record ScoreResponse(Integer rank) {
}
