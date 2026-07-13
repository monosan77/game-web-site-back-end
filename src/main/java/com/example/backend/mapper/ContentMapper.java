package com.example.backend.mapper;

import com.example.backend.dto.response.ContentResponse;
import com.example.backend.entity.Content;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = CategoryMapper.class)
public interface ContentMapper {

    @Mapping(target = "recommended", source = "recommended")
    ContentResponse toResponse(Content content, boolean recommended);
}
