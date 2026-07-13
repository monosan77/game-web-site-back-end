package com.example.backend.mapper;

import com.example.backend.dto.response.CategoryResponse;
import com.example.backend.entity.Category;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    CategoryResponse toCategoryResponse(Category category);
}
