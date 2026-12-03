package com.example.backend.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import lombok.RequiredArgsConstructor;
import org.springframework.security.jackson.SecurityJacksonModules;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;

/**
 * OAuth2の認可リクエスト（state等）と、ログイン後の戻り先パスをCookieに保持する。
 * back-endをステートレスに保つため、デフォルトのHttpSessionベースの実装の代わりに使用する。
 */
@Component
@RequiredArgsConstructor
public class HttpCookieOAuth2AuthorizationRequestRepository
        implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    public static final String REDIRECT_PARAM = "redirect";

    private static final String AUTHORIZATION_REQUEST_COOKIE = "oauth2AuthRequest";
    private static final String REDIRECT_COOKIE = "oauth2Redirect";
    private static final int COOKIE_MAX_AGE_SECONDS = 300;
    private static final String DEFAULT_REDIRECT_PATH = "/";
    private static final int REDIRECT_PATH_MAX_LENGTH = 512;

    // Spring Security提供のMixin（許可リスト方式の型情報）でシリアライズし、任意クラスのデシリアライズを防ぐ。
    // 各モジュールが復元してよい型を validator のビルダーに登録する（OAuth2 クライアントのモジュールも含まれる）
    private static final JsonMapper JSON_MAPPER = JsonMapper.builder()
            .addModules(SecurityJacksonModules.getModules(
                    HttpCookieOAuth2AuthorizationRequestRepository.class.getClassLoader(),
                    BasicPolymorphicTypeValidator.builder()))
            .build();

    private final JwtProperties jwtProperties;

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        return CookieUtils.get(request, AUTHORIZATION_REQUEST_COOKIE)
                .map(this::deserialize)
                .orElse(null);
    }

    @Override
    public void saveAuthorizationRequest(
            OAuth2AuthorizationRequest authorizationRequest,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        if (authorizationRequest == null) {
            removeCookies(response);
            return;
        }
        CookieUtils.add(response, AUTHORIZATION_REQUEST_COOKIE, serialize(authorizationRequest),
                COOKIE_MAX_AGE_SECONDS, jwtProperties.cookieSecure());
        String redirectPath = sanitizeRedirectPath(request.getParameter(REDIRECT_PARAM));
        CookieUtils.add(response, REDIRECT_COOKIE, URLEncoder.encode(redirectPath, StandardCharsets.UTF_8),
                COOKIE_MAX_AGE_SECONDS, jwtProperties.cookieSecure());
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        OAuth2AuthorizationRequest authorizationRequest = loadAuthorizationRequest(request);
        // 戻り先Cookieは成功/失敗ハンドラで参照するため、ここでは認可リクエストのみ削除する
        CookieUtils.delete(response, AUTHORIZATION_REQUEST_COOKIE, jwtProperties.cookieSecure());
        return authorizationRequest;
    }

    /** ログイン開始時に指定された戻り先パス（未指定・不正な場合は "/"） */
    public String getRedirectPath(HttpServletRequest request) {
        return CookieUtils.get(request, REDIRECT_COOKIE)
                .map(value -> URLDecoder.decode(value, StandardCharsets.UTF_8))
                .map(HttpCookieOAuth2AuthorizationRequestRepository::sanitizeRedirectPath)
                .orElse(DEFAULT_REDIRECT_PATH);
    }

    public void removeCookies(HttpServletResponse response) {
        CookieUtils.delete(response, AUTHORIZATION_REQUEST_COOKIE, jwtProperties.cookieSecure());
        CookieUtils.delete(response, REDIRECT_COOKIE, jwtProperties.cookieSecure());
    }

    /**
     * オープンリダイレクト防止のため、"/" で始まる相対パスのみ許可する。
     * "//"（プロトコル相対URL）、"\"、ASCII印字可能文字以外を含むものは "/" に置き換える。
     */
    static String sanitizeRedirectPath(String path) {
        if (path == null
                || path.length() > REDIRECT_PATH_MAX_LENGTH
                || !path.startsWith("/")
                || path.startsWith("//")
                || path.contains("\\")
                || !path.chars().allMatch(c -> c >= 0x21 && c <= 0x7E)) {
            return DEFAULT_REDIRECT_PATH;
        }
        return path;
    }

    private String serialize(OAuth2AuthorizationRequest authorizationRequest) {
        try {
            byte[] json = JSON_MAPPER.writeValueAsBytes(authorizationRequest);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(json);
        } catch (JacksonException e) {
            throw new IllegalStateException("Failed to serialize OAuth2AuthorizationRequest", e);
        }
    }

    private OAuth2AuthorizationRequest deserialize(String value) {
        try {
            byte[] json = Base64.getUrlDecoder().decode(value);
            return JSON_MAPPER.readValue(json, OAuth2AuthorizationRequest.class);
        } catch (Exception e) {
            // 改ざん・破損したCookieは認可リクエストなしとして扱う（stateが一致せず認証失敗となる）
            return null;
        }
    }
}
