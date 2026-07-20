package com.example.backend.mapper;

import com.example.backend.dto.response.PlayHistoryResponse;
import com.example.backend.entity.PlayHistory;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", uses = ContentMapper.class)
public interface PlayHistoryMapper {

    PlayHistoryResponse toResponse(PlayHistory playHistory);
}
