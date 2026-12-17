package com.example.backend.service;

import com.example.backend.dto.request.LoginRequest;
import com.example.backend.dto.request.RegisterRequest;
import com.example.backend.dto.response.AuthResponse;
import com.example.backend.dto.response.UserResponse;
import com.example.backend.entity.RefreshToken;
import com.example.backend.entity.User;
import com.example.backend.enums.AuthProvider;
import com.example.backend.exception.BusinessException;
import com.example.backend.exception.ErrorCode;
import com.example.backend.mapper.UserMapper;
import com.example.backend.repository.ContentRepository;
import com.example.backend.repository.FavoriteRepository;
import com.example.backend.repository.PlayHistoryRepository;
import com.example.backend.repository.ScoreRepository;
import com.example.backend.repository.RefreshTokenRepository;
import com.example.backend.repository.UserRepository;
import com.example.backend.security.AuthCookies;
import com.example.backend.security.CookieUtils;
import com.example.backend.security.JwtProperties;
import com.example.backend.security.JwtProvider;
import com.example.backend.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String INVALID_CREDENTIALS_MESSAGE = "メールアドレスまたはパスワードが正しくありません";
    // users.nickname / users.icon_url のカラム長
    private static final int NICKNAME_MAX_LENGTH = 50;
    private static final int ICON_URL_MAX_LENGTH = 500;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final JwtProperties jwtProperties;
    private final UserMapper userMapper;
    private final LoginRateLimiter loginRateLimiter;
    private final FavoriteRepository favoriteRepository;
    private final ScoreRepository scoreRepository;
    private final PlayHistoryRepository playHistoryRepository;
    private final ContentRepository contentRepository;
    private final NicknamePolicy nicknamePolicy;

    @Transactional
    public void register(RegisterRequest request, Optional<String> clientIp) {
        loginRateLimiter.beforeRegister(clientIp);
        nicknamePolicy.check(request.nickname().strip());
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }
        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .provider(AuthProvider.EMAIL)
                .nickname(request.nickname().strip())
                .build();
        userRepository.save(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, Optional<String> clientIp, HttpServletResponse response) {
        loginRateLimiter.beforeLogin(clientIp, request.email());

        // 登録されていないメールアドレスも失敗として数える（登録の有無で動きを変えると、登録されているかが分かってしまう）
        User user = userRepository.findByEmail(request.email()).orElse(null);
        if (user == null || user.getPasswordHash() == null
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            loginRateLimiter.loginFailed(request.email());
            throw new BusinessException(ErrorCode.UNAUTHORIZED, INVALID_CREDENTIALS_MESSAGE);
        }

        loginRateLimiter.loginSucceeded(request.email());
        return issueTokens(user, response);
    }

    /**
     * Googleログイン。emailが一致するユーザーが存在すればprovider に関わらずそのユーザーとしてログインし、
     * 存在しなければ provider=GOOGLE で作成する。既存ユーザーのプロフィールは上書きしない。
     */
    @Transactional
    public AuthResponse loginWithGoogle(String email, String name, String pictureUrl, HttpServletResponse response) {
        User user = userRepository.findByEmail(email)
                .orElseGet(() -> userRepository.save(User.builder()
                        .email(email)
                        .provider(AuthProvider.GOOGLE)
                        .nickname(googleNickname(name, email))
                        .iconUrl(pictureUrl != null && pictureUrl.length() <= ICON_URL_MAX_LENGTH ? pictureUrl : null)
                        .build()));

        return issueTokens(user, response);
    }

    @Transactional
    public AuthResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        String token = CookieUtils.get(request, AuthCookies.REFRESH_TOKEN).orElse(null);
        if (token == null || !jwtProvider.isValidRefreshToken(token)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash(token))
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));

        if (stored.getExpiresAt().isBefore(OffsetDateTime.now())) {
            refreshTokenRepository.delete(stored);
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        User user = stored.getUser();
        refreshTokenRepository.delete(stored);

        return issueTokens(user, response);
    }

    @Transactional
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        CookieUtils.get(request, AuthCookies.REFRESH_TOKEN)
                .flatMap(token -> refreshTokenRepository.findByTokenHash(hash(token)))
                .ifPresent(refreshTokenRepository::delete);
        CookieUtils.delete(response, AuthCookies.ACCESS_TOKEN, jwtProperties.cookieSecure());
        CookieUtils.delete(response, AuthCookies.REFRESH_TOKEN, jwtProperties.cookieSecure());
    }

    /**
     * 退会。アカウントと、そのユーザーのデータ（スコア・お気に入り・プレイ履歴・Refresh Token）をすべて削除し、
     * ログインの Cookie も消す（doc-repo/03-api/api-design.md「退会（アカウントの削除）」）。
     * 外部キーに ON DELETE CASCADE がないため、ユーザーを参照している行から順に消す。
     * プレイ回数は誰が遊んだかを含まない数のため減らさない
     */
    @Transactional
    public void deleteAccount(UUID userId, HttpServletResponse response) {
        // お気に入りにしていたコンテンツのお気に入り数を減らしてから、お気に入りを消す
        for (UUID contentId : favoriteRepository.findContentIdsByUserId(userId)) {
            contentRepository.decrementFavoriteCount(contentId);
        }
        favoriteRepository.deleteAllByUserId(userId);
        scoreRepository.deleteAllByUserId(userId);
        playHistoryRepository.deleteAllByUserId(userId);
        refreshTokenRepository.deleteAllByUserId(userId);
        userRepository.deleteById(userId);

        CookieUtils.delete(response, AuthCookies.ACCESS_TOKEN, jwtProperties.cookieSecure());
        CookieUtils.delete(response, AuthCookies.REFRESH_TOKEN, jwtProperties.cookieSecure());
    }

    public UserResponse getMe(UserPrincipal principal) {
        return userMapper.toUserResponse(principal.getUser());
    }

    private AuthResponse issueTokens(User user, HttpServletResponse response) {
        String accessToken = jwtProvider.generateAccessToken(user.getId());
        String refreshToken = jwtProvider.generateRefreshToken(user.getId());

        OffsetDateTime expiresAt = OffsetDateTime.now().plus(Duration.ofMillis(jwtProperties.refreshTokenExpiration()));
        refreshTokenRepository.save(RefreshToken.builder()
                .user(user)
                .tokenHash(hash(refreshToken))
                .expiresAt(expiresAt)
                .build());

        CookieUtils.add(response, AuthCookies.ACCESS_TOKEN, accessToken,
                jwtProperties.accessTokenExpiration() / 1000, jwtProperties.cookieSecure());
        CookieUtils.add(response, AuthCookies.REFRESH_TOKEN, refreshToken,
                jwtProperties.refreshTokenExpiration() / 1000, jwtProperties.cookieSecure());

        return new AuthResponse(Instant.now().plusMillis(jwtProperties.accessTokenExpiration()));
    }

    private String googleNickname(String name, String email) {
        String nickname = (name == null || name.isBlank()) ? email.substring(0, email.indexOf('@')) : name.strip();
        // サロゲートペアを分断しないよう、コードポイント単位で切り詰める
        return nickname.codePoints()
                .limit(NICKNAME_MAX_LENGTH)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
