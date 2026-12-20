package com.example.backend.repository;

import com.example.backend.entity.AbyssPlayer;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AbyssPlayerRepository extends JpaRepository<AbyssPlayer, UUID> {
}
