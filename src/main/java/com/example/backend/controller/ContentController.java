package com.example.backend.controller;

import com.example.backend.dto.response.ContentDetailResponse;
import com.example.backend.dto.response.ContentListResponse;
import com.example.backend.enums.ContentType;
import com.example.backend.security.UserPrincipal;
import com.example.backend.service.ContentService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/contents")
@RequiredArgsConstructor
public class ContentController {

    private final ContentService contentService;

    @GetMapping
    public ContentListResponse getContents(
            @RequestParam(required = false) ContentType type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Boolean recommend,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return contentService.getContents(type, category, keyword, sort, recommend, page, size);
    }

    @GetMapping("/{slug}")
    public ContentDetailResponse getContent(
            @PathVariable String slug,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        UUID userId = principal != null ? principal.getId() : null;
        return contentService.getContentDetail(slug, userId);
    }

    // プレイ画面を開いたときに呼ばれ、プレイ回数を数える（ログイン不要）
    @PostMapping("/{slug}/plays")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recordPlay(@PathVariable String slug) {
        contentService.recordPlay(slug);
    }
}
