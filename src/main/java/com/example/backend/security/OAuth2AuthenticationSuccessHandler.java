package com.example.backend.security;

import com.example.backend.config.FrontendProperties;
import com.example.backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * Googleログイン成功時に、ユーザーの検索/作成とトークン発行を行い、ログイン開始時の画面へリダイレクトする。
 */
@Component
@RequiredArgsConstructor
public class OAuth2AuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final AuthService authService;
    private final HttpCookieOAuth2AuthorizationRequestRepository authorizationRequestRepository;
    private final OAuth2AuthenticationFailureHandler failureHandler;
    private final FrontendProperties frontendProperties;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = oAuth2User.getAttribute("email");
        Boolean emailVerified = oAuth2User.getAttribute("email_verified");

        // emailで既存アカウントと紐付けるため、Google側で検証済みのメールアドレスのみ許可する
        if (email == null || !Boolean.TRUE.equals(emailVerified)) {
            failureHandler.onAuthenticationFailure(request, response,
                    new OAuth2AuthenticationException(new OAuth2Error("email_not_verified")));
            return;
        }

        String redirectPath = authorizationRequestRepository.getRedirectPath(request);
        authorizationRequestRepository.removeCookies(response);

        authService.loginWithGoogle(email, oAuth2User.getAttribute("name"), oAuth2User.getAttribute("picture"), response);

        response.sendRedirect(frontendProperties.baseUrl() + redirectPath);
    }
}
