package com.example.backend.repository;

import com.example.backend.entity.AbyssSave;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AbyssSaveRepository extends JpaRepository<AbyssSave, UUID> {
}
