package com.example.backend.mapper;

import com.example.backend.dto.response.TagResponse;
import com.example.backend.entity.Tag;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface TagMapper {

    TagResponse toTagResponse(Tag tag);
}
