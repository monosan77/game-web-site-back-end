package com.example.backend.mapper;

import com.example.backend.dto.response.ContentDetailResponse;
import com.example.backend.dto.response.ContentResponse;
import com.example.backend.dto.response.ContentSummaryResponse;
import com.example.backend.dto.response.FavoriteResponse;
import com.example.backend.entity.Content;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {CategoryMapper.class, TagMapper.class})
public interface ContentMapper {

    @Mapping(target = "recommended", source = "recommended")
    ContentResponse toResponse(Content content, boolean recommended);

    @Mapping(target = "isFavorite", source = "isFavorite")
    @Mapping(target = "myBestScore", source = "myBestScore")
    @Mapping(target = "myRank", source = "myRank")
    // よくある質問がないときは null ではなく空配列にする（api-design.md）
    @Mapping(target = "faq", source = "content.faq", defaultExpression = "java(java.util.List.of())")
    ContentDetailResponse toDetailResponse(Content content, boolean isFavorite, Integer myBestScore, Integer myRank);

    FavoriteResponse toFavoriteResponse(Content content);

    ContentSummaryResponse toSummaryResponse(Content content);
}
