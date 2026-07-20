package com.example.backend.repository;

import com.example.backend.entity.PlayHistory;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayHistoryRepository extends JpaRepository<PlayHistory, UUID> {

    Page<PlayHistory> findByUserId(UUID userId, Pageable pageable);
}
