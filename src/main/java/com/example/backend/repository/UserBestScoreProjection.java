package com.example.backend.repository;

import java.util.UUID;

public interface UserBestScoreProjection {

    UUID getContentId();

    Integer getBestScore();
}
