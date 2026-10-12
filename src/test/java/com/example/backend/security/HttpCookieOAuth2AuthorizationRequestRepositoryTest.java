package com.example.backend.security;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

class HttpCookieOAuth2AuthorizationRequestRepositoryTest {

    private final HttpCookieOAuth2AuthorizationRequestRepository repository =
            new HttpCookieOAuth2AuthorizationRequestRepository(new JwtProperties("secret", 900000, 604800000, false));

    @ParameterizedTest
    @ValueSource(strings = {"/", "/games/2048", "/games?type=GAME&page=2", "/profile#favorites"})
    void sanitizeRedirectPath_allowsRelativePath(String path) {
        assertThat(HttpCookieOAuth2AuthorizationRequestRepository.sanitizeRedirectPath(path)).isEqualTo(path);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "https://evil.example.com", "//evil.example.com", "/\\evil.example.com",
            "games", "/games\r\nSet-Cookie:x=y", "/ゲーム", "/a b"})
    void sanitizeRedirectPath_rejectsUnsafePath(String path) {
        assertThat(HttpCookieOAuth2AuthorizationRequestRepository.sanitizeRedirectPath(path)).isEqualTo("/");
    }

    @Test
    void saveAndLoad_roundTripsAuthorizationRequestAndRedirectPath() {
        OAuth2AuthorizationRequest authorizationRequest = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
                .clientId("client-id")
                .redirectUri("http://localhost:3000/api/v1/login/oauth2/code/google")
                .scopes(Set.of("openid", "profile", "email"))
                .state("state-value")
                .additionalParameters(Map.of("nonce", "nonce-hash"))
                .attributes(Map.of("registration_id", "google", "nonce", "nonce-value"))
                .build();

        MockHttpServletRequest startRequest = new MockHttpServletRequest();
        startRequest.setParameter("redirect", "/games/2048?tab=ranking");
        MockHttpServletResponse startResponse = new MockHttpServletResponse();
        repository.saveAuthorizationRequest(authorizationRequest, startRequest, startResponse);

        MockHttpServletRequest callbackRequest = new MockHttpServletRequest();
        callbackRequest.setCookies(toCookies(startResponse));

        OAuth2AuthorizationRequest loaded = repository.loadAuthorizationRequest(callbackRequest);
        assertThat(loaded).isNotNull();
        assertThat(loaded.getState()).isEqualTo("state-value");
        assertThat(loaded.getRedirectUri()).isEqualTo(authorizationRequest.getRedirectUri());
        assertThat(loaded.getScopes()).containsExactlyInAnyOrder("openid", "profile", "email");
        assertThat((String) loaded.getAttribute("registration_id")).isEqualTo("google");
        assertThat(repository.getRedirectPath(callbackRequest)).isEqualTo("/games/2048?tab=ranking");
    }

    @Test
    void loadAuthorizationRequest_returnsNullForTamperedCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("oauth2AuthRequest", "not-a-valid-value"));

        assertThat(repository.loadAuthorizationRequest(request)).isNull();
    }

    @Test
    void getRedirectPath_defaultsToRootWithoutCookie() {
        assertThat(repository.getRedirectPath(new MockHttpServletRequest())).isEqualTo("/");
    }

    private Cookie[] toCookies(MockHttpServletResponse response) {
        List<String> setCookies = response.getHeaders(HttpHeaders.SET_COOKIE);
        return setCookies.stream()
                .map(header -> header.split(";", 2)[0].split("=", 2))
                .map(pair -> new Cookie(pair[0], pair[1]))
                .toArray(Cookie[]::new);
    }
}
