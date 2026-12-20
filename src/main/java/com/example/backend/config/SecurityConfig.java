package com.example.backend.config;

import com.example.backend.repository.UserRepository;
import com.example.backend.security.CsrfCookieFilter;
import com.example.backend.security.HttpCookieOAuth2AuthorizationRequestRepository;
import com.example.backend.security.JwtAccessDeniedHandler;
import com.example.backend.security.JwtAuthenticationEntryPoint;
import com.example.backend.security.JwtAuthenticationFilter;
import com.example.backend.security.JwtProvider;
import com.example.backend.security.OAuth2AuthenticationFailureHandler;
import com.example.backend.security.OAuth2AuthenticationSuccessHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.session.SessionManagementFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    // ブラウザは front-end と同一オリジンの /api/v1/* を経由するため、OAuth2のエンドポイントも /api/v1 配下に置く
    private static final String OAUTH2_AUTHORIZATION_BASE_URI = "/api/v1/oauth2/authorization";
    private static final String OAUTH2_REDIRECTION_BASE_URI = "/api/v1/login/oauth2/code/*";

    private final UserRepository userRepository;
    private final JwtProvider jwtProvider;
    private final UserDetailsService userDetailsService;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    // OAuth2のハンドラは AuthService（→ PasswordEncoder）に依存するため、循環参照を避けてメソッド引数で受け取る
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            HttpCookieOAuth2AuthorizationRequestRepository authorizationRequestRepository,
            OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler,
            OAuth2AuthenticationFailureHandler oAuth2AuthenticationFailureHandler
    ) throws Exception {
        CsrfTokenRequestAttributeHandler csrfTokenRequestHandler = new CsrfTokenRequestAttributeHandler();

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrfTokenRequestHandler)
                        // STATELESS では JWT認証の毎リクエストが SessionManagementFilter に「新規ログイン」とみなされ、
                        // 既定の CsrfAuthenticationStrategy によりCSRFトークンが毎回再生成されてしまうため無効化する
                        .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                        .accessDeniedHandler(jwtAccessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/contents/**", "/api/v1/categories/**",
                                "/api/v1/abyss/graves", "/api/v1/abyss/my-graves").permitAll()
                        // 深淵の墓標の冒険者・墓標はログインと結びつけない（進み具合の保存 /api/v1/abyss/save はログインが必要）
                        .requestMatchers(HttpMethod.PUT, "/api/v1/abyss/players/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/abyss/graves", "/api/v1/abyss/graves/*/take")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login",
                                "/api/v1/auth/refresh", "/api/v1/auth/logout", "/api/v1/contents/*/plays",
                                "/api/v1/contents/*/guest-scores")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, OAUTH2_AUTHORIZATION_BASE_URI + "/**",
                                OAUTH2_REDIRECTION_BASE_URI)
                        .permitAll()
                        .requestMatchers("/actuator/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(oauth2 -> oauth2
                        .authorizationEndpoint(endpoint -> endpoint
                                .baseUri(OAUTH2_AUTHORIZATION_BASE_URI)
                                .authorizationRequestRepository(authorizationRequestRepository))
                        .redirectionEndpoint(endpoint -> endpoint.baseUri(OAUTH2_REDIRECTION_BASE_URI))
                        .successHandler(oAuth2AuthenticationSuccessHandler)
                        .failureHandler(oAuth2AuthenticationFailureHandler))
                .addFilterAfter(new CsrfCookieFilter(), SessionManagementFilter.class)
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtProvider, userRepository),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
