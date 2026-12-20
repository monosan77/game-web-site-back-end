package com.example.backend.service;

import com.example.backend.dto.request.AbyssSaveRequest;
import com.example.backend.dto.response.AbyssSaveResponse;
import com.example.backend.dto.response.AbyssSaveRevisionResponse;
import com.example.backend.entity.AbyssSave;
import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.repository.AbyssSaveRepository;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * ログインしたユーザーの深淵の墓標の進み具合（doc-repo/03-api/api-design.md「進み具合の取得」「進み具合の保存」）。
 * 中身は front-end の JSON のまま持ち、見ない。revision で、ほかの PC で先に保存されていないかを確かめる
 */
@Service
@RequiredArgsConstructor
public class AbyssSaveService {

    /** 進み具合の JSON の大きさの上限（バイト） */
    static final int MAX_BYTES = 256 * 1024;

    private final AbyssSaveRepository saveRepository;
    private final AbyssGuard guard;
    private final JsonMapper jsonMapper;

    @Transactional(readOnly = true)
    public AbyssSaveResponse get(UUID userId) {
        AbyssSave save = saveRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        return new AbyssSaveResponse(jsonMapper.readTree(save.getData()), save.getRevision(), save.getUpdatedAt());
    }

    @Transactional
    public AbyssSaveRevisionResponse put(UUID userId, AbyssSaveRequest request) {
        guard.checkSave(userId);
        if (!request.data().isObject()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        String data = jsonMapper.writeValueAsString(request.data());
        if (data.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "進み具合が大きすぎます");
        }
        AbyssSave save = saveRepository.findById(userId).orElse(null);
        Integer current = save == null ? null : save.getRevision();
        if (!Objects.equals(current, request.revision())) {
            throw new BusinessException(ErrorCode.SAVE_CONFLICT);
        }
        if (save == null) {
            save = AbyssSave.builder().userId(userId).revision(0).build();
        }
        save.setData(data);
        save.setRevision(save.getRevision() + 1);
        save.setUpdatedAt(OffsetDateTime.now());
        saveRepository.save(save);
        return new AbyssSaveRevisionResponse(save.getRevision());
    }
}
