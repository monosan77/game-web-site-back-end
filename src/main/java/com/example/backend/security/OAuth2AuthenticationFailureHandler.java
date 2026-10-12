package com.example.backend.security;

import com.example.backend.config.FrontendProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Googleログイン失敗時に、ログイン開始時の画面へ authError=oauth_failed を付けてリダイレクトする。
 */
@Component
@RequiredArgsConstructor
public class OAuth2AuthenticationFailureHandler implements AuthenticationFailureHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2AuthenticationFailureHandler.class);
    private static final String AUTH_ERROR_PARAM = "authError";
    private static final String AUTH_ERROR_VALUE = "oauth_failed";

    private final HttpCookieOAuth2AuthorizationRequestRepository authorizationRequestRepository;
    private final FrontendProperties frontendProperties;

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {
        log.warn("OAuth2 login failed: {}", exception.getMessage());

        String redirectPath = authorizationRequestRepository.getRedirectPath(request);
        authorizationRequestRepository.removeCookies(response);

        String redirectUrl = UriComponentsBuilder.fromUriString(frontendProperties.baseUrl() + redirectPath)
                .replaceQueryParam(AUTH_ERROR_PARAM, AUTH_ERROR_VALUE)
                .build()
                .toUriString();
        response.sendRedirect(redirectUrl);
    }
}
