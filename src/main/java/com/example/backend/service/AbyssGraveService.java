package com.example.backend.service;

import com.example.backend.dto.abyss.AbyssLoot;
import com.example.backend.dto.request.AbyssGraveRequest;
import com.example.backend.dto.response.AbyssGraveCreatedResponse;
import com.example.backend.dto.response.AbyssGraveListResponse;
import com.example.backend.dto.response.AbyssGraveResponse;
import com.example.backend.dto.response.AbyssMyGraveListResponse;
import com.example.backend.dto.response.AbyssMyGraveResponse;
import com.example.backend.dto.response.AbyssPlayerResponse;
import com.example.backend.dto.response.AbyssTakeResponse;
import com.example.backend.entity.AbyssGrave;
import com.example.backend.entity.AbyssPlayer;
import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.repository.AbyssGraveRepository;
import com.example.backend.repository.AbyssPlayerRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * 深淵の墓標のみんなの墓標（doc-repo/03-api/api-design.md「Abyss API」、06-games/abyss/README.md 9節）。
 * 冒険者はログインと結びつけず、front-end がブラウザで作った ID で扱う
 */
@Service
@RequiredArgsConstructor
public class AbyssGraveService {

    private static final Logger log = LoggerFactory.getLogger(AbyssGraveService.class);

    /** 名前を決めていない冒険者の名前 */
    static final String NAMELESS = "名もなき冒険者";
    static final int NAME_MAX_LENGTH = 12;
    /** 1つの階で調べられる墓標の数 */
    static final int FLOOR_GRAVES = 9;
    /** この週の数より前の墓標は消す */
    static final int KEEP_WEEKS = 8;

    private final AbyssPlayerRepository playerRepository;
    private final AbyssGraveRepository graveRepository;
    private final AbyssLootPolicy lootPolicy;
    private final AbyssMessagePolicy messagePolicy;
    private final NicknamePolicy nicknamePolicy;
    private final AbyssGuard guard;
    private final JsonMapper jsonMapper;

    @Transactional
    public AbyssPlayerResponse setName(UUID playerId, String rawName, Optional<String> clientIp) {
        String name = rawName.strip();
        if (name.isEmpty() || name.codePointCount(0, name.length()) > NAME_MAX_LENGTH
                || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        nicknamePolicy.check(name);
        guard.checkName(playerId, clientIp);
        AbyssPlayer player = findOrCreate(playerId);
        player.setName(name);
        playerRepository.save(player);
        return new AbyssPlayerResponse(name);
    }

    @Transactional(readOnly = true)
    public AbyssGraveListResponse listFloor(int week, int floor, UUID playerId) {
        checkWeek(week);
        if (floor < 1 || floor > 100) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        List<AbyssGraveResponse> graves = graveRepository
                .findForFloor(week, floor, playerId, PageRequest.of(0, FLOOR_GRAVES)).stream()
                .map(g -> new AbyssGraveResponse(g.getId(), g.getName(), g.getMessage(), g.getStyle(), g.getX(),
                        g.getY(), g.getPlayerId().equals(playerId), g.getHasLoot(), g.getTakenByName()))
                .toList();
        long stones = Math.max(0, graveRepository.countByWeekAndFloor(week, floor) - graves.size());
        return new AbyssGraveListResponse(graves, stones);
    }

    @Transactional
    public AbyssGraveCreatedResponse create(AbyssGraveRequest request, Optional<String> clientIp) {
        checkWeek(request.week());
        guard.checkGrave(request.playerId(), clientIp);
        AbyssPlayer player = findOrCreate(request.playerId());
        AbyssLoot loot = request.loot() == null ? AbyssLoot.EMPTY : request.loot();
        Optional<String> violation = lootPolicy.violation(loot, request.floor());
        if (violation.isPresent()) {
            log.warn("深淵の墓標の遺品がありえる範囲から外れていたので外した: player={} floor={} reason={}",
                    request.playerId(), request.floor(), violation.get());
            loot = AbyssLoot.EMPTY;
        }
        AbyssLoot stored = new AbyssLoot(loot.gold() == null ? 0 : loot.gold(),
                loot.weapons() == null ? List.of() : loot.weapons());
        AbyssGrave grave = graveRepository.save(AbyssGrave.builder()
                .id(UUID.randomUUID())
                .playerId(player.getId())
                .week(request.week())
                .floor(request.floor())
                .x(request.x())
                .y(request.y())
                .name(nameOf(player))
                .message(messagePolicy.message(request.message()))
                .style(messagePolicy.style(request.style()))
                .loot(jsonMapper.writeValueAsString(stored))
                .hasLoot(!stored.isEmpty())
                .build());
        return new AbyssGraveCreatedResponse(grave.getId(), violation.isEmpty());
    }

    /** 遺品を拾う。先に拾われていたら 409（GRAVE_TAKEN）。ほかの人の墓標は今週か先週のものだけ */
    @Transactional
    public AbyssTakeResponse take(UUID graveId, UUID playerId) {
        guard.checkTake(playerId);
        AbyssPlayer player = findOrCreate(playerId);
        int updated = graveRepository.take(graveId, playerId, nameOf(player), AbyssWeek.current() - 1);
        AbyssGrave grave = graveRepository.findById(graveId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        boolean own = grave.getPlayerId().equals(playerId);
        if (updated == 1) {
            AbyssLoot loot = jsonMapper.readValue(grave.getLoot(), AbyssLoot.class);
            return new AbyssTakeResponse(loot.gold() == null ? 0 : loot.gold(),
                    loot.weapons() == null ? List.of() : loot.weapons(), own);
        }
        if (!own && grave.getWeek() < AbyssWeek.current() - 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (grave.getTakenBy() != null) {
            String by = grave.getTakenBy().equals(playerId) ? "あなた" : grave.getTakenByName() + " さん";
            throw new BusinessException(ErrorCode.GRAVE_TAKEN, "ひと足遅かった。" + by + "が先に拾っていった");
        }
        // はじめから遺品のない墓標
        return new AbyssTakeResponse(0, List.of(), own);
    }

    @Transactional(readOnly = true)
    public AbyssMyGraveListResponse myGraves(UUID playerId) {
        return new AbyssMyGraveListResponse(graveRepository.findByPlayerIdOrderByCreatedAtDesc(playerId).stream()
                .map(g -> new AbyssMyGraveResponse(g.getId(), g.getWeek(), g.getFloor(), g.getHasLoot(),
                        g.getTakenByName(), playerId.equals(g.getTakenBy()), g.getTakenAt()))
                .toList());
    }

    /** 古い墓標を消す（週に1回）。消した数を返す */
    @Transactional
    public int deleteOld() {
        return graveRepository.deleteOlderThan(AbyssWeek.current() - KEEP_WEEKS);
    }

    /** 潜り始めた週の墓標を扱うため、今週と先週だけ受け付ける */
    private static void checkWeek(int week) {
        int now = AbyssWeek.current();
        if (week != now && week != now - 1) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    private AbyssPlayer findOrCreate(UUID playerId) {
        return playerRepository.findById(playerId)
                .orElseGet(() -> playerRepository.save(AbyssPlayer.builder().id(playerId).build()));
    }

    private static String nameOf(AbyssPlayer player) {
        return player.getName() == null ? NAMELESS : player.getName();
    }
}
