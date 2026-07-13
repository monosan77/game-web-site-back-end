package com.example.backend.repository;

import com.example.backend.entity.Score;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoreRepository extends JpaRepository<Score, UUID> {
}
