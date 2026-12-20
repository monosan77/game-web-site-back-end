package com.example.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

/** 深淵の墓標の進み具合の保存。revision はもとにした版（初めて保存するときは null） */
public record AbyssSaveRequest(@NotNull JsonNode data, Integer revision) {
}
