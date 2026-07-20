package com.example.backend.service;

import com.example.backend.dto.response.PaginationResponse;
import com.example.backend.dto.response.PlayHistoryListResponse;
import com.example.backend.dto.response.PlayHistoryResponse;
import com.example.backend.entity.PlayHistory;
import com.example.backend.mapper.PlayHistoryMapper;
import com.example.backend.repository.PlayHistoryRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlayHistoryService {

    private final PlayHistoryRepository playHistoryRepository;
    private final PlayHistoryMapper playHistoryMapper;

    @Transactional(readOnly = true)
    public PlayHistoryListResponse getHistory(UUID userId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), size, Sort.by(Sort.Direction.DESC, "playedAt"));
        Page<PlayHistory> result = playHistoryRepository.findByUserId(userId, pageable);

        List<PlayHistoryResponse> history = result.getContent().stream()
                .map(playHistoryMapper::toResponse)
                .toList();

        PaginationResponse pagination = new PaginationResponse(page, size, result.getTotalElements(), result.getTotalPages());
        return new PlayHistoryListResponse(history, pagination);
    }
}
