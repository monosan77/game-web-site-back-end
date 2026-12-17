package com.example.backend.repository;

public interface RankingEntryProjection {

    String getNickname();

    String getIconUrl();

    Integer getBestScore();

    Boolean getIsGuest();
}
