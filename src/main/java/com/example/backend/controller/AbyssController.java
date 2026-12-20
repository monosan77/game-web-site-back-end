package com.example.backend.controller;

import com.example.backend.dto.request.AbyssGraveRequest;
import com.example.backend.dto.request.AbyssPlayerRequest;
import com.example.backend.dto.request.AbyssSaveRequest;
import com.example.backend.dto.request.AbyssTakeRequest;
import com.example.backend.dto.response.AbyssGraveCreatedResponse;
import com.example.backend.dto.response.AbyssGraveListResponse;
import com.example.backend.dto.response.AbyssMyGraveListResponse;
import com.example.backend.dto.response.AbyssPlayerResponse;
import com.example.backend.dto.response.AbyssSaveResponse;
import com.example.backend.dto.response.AbyssSaveRevisionResponse;
import com.example.backend.dto.response.AbyssTakeResponse;
import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.security.ClientIp;
import com.example.backend.security.UserPrincipal;
import com.example.backend.service.AbyssGraveService;
import com.example.backend.service.AbyssSaveService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 深淵の墓標（slug abyss）のみんなの墓標と進み具合（doc-repo/03-api/api-design.md「Abyss API」）。
 * 墓標は認証不要（冒険者の ID で扱う）。進み具合はログインが必要
 */
@RestController
@RequestMapping("/api/v1/abyss")
@RequiredArgsConstructor
public class AbyssController {

    /** GET で自分の冒険者の ID を送るヘッダー（URL に入れてログに残さないため） */
    static final String PLAYER_HEADER = "X-Abyss-Player";

    private final AbyssGraveService graveService;
    private final AbyssSaveService saveService;

    @PutMapping("/players/{playerId}")
    public AbyssPlayerResponse setName(
            @PathVariable UUID playerId,
            @Valid @RequestBody AbyssPlayerRequest request,
            HttpServletRequest httpRequest
    ) {
        return graveService.setName(playerId, request.name(), ClientIp.from(httpRequest));
    }

    @GetMapping("/graves")
    public AbyssGraveListResponse listGraves(
            @RequestParam int week,
            @RequestParam int floor,
            @RequestHeader(name = PLAYER_HEADER, required = false) UUID playerId
    ) {
        return graveService.listFloor(week, floor, playerId);
    }

    @PostMapping("/graves")
    @ResponseStatus(HttpStatus.CREATED)
    public AbyssGraveCreatedResponse createGrave(
            @Valid @RequestBody AbyssGraveRequest request,
            HttpServletRequest httpRequest
    ) {
        return graveService.create(request, ClientIp.from(httpRequest));
    }

    @PostMapping("/graves/{graveId}/take")
    public AbyssTakeResponse take(@PathVariable UUID graveId, @Valid @RequestBody AbyssTakeRequest request) {
        return graveService.take(graveId, request.playerId());
    }

    @GetMapping("/my-graves")
    public AbyssMyGraveListResponse myGraves(@RequestHeader(name = PLAYER_HEADER, required = false) UUID playerId) {
        if (playerId == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return graveService.myGraves(playerId);
    }

    @GetMapping("/save")
    public AbyssSaveResponse getSave(@AuthenticationPrincipal UserPrincipal principal) {
        return saveService.get(principal.getId());
    }

    @PutMapping("/save")
    public AbyssSaveRevisionResponse putSave(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AbyssSaveRequest request
    ) {
        return saveService.put(principal.getId(), request);
    }
}
