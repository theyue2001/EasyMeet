package com.example.demo;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.boot.autoconfigure.security.servlet.PathRequest;

import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class SecurityConfig {

    @Autowired
    private CustomOAuth2SuccessHandler successHandler;

    @Autowired
    private JwtFilter jwtFilter;

    @Autowired
    private ClientRegistrationRepository clientRegistrationRepository;

    // ---------------------------
    // Chain #1：專管登入/OAuth（不掛 JWT 濾器）
    // ---------------------------
    @Bean
    @Order(1)
    public SecurityFilterChain oauthChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher(
                "/api/auth/login/google",
                "/oauth2/**",
                "/login/oauth2/**",
                "/error",
                "/favicon.ico"
            )
            .cors(c -> c.configurationSource(corsConfigurationSource()))
            .csrf(cs -> cs.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PathRequest.toStaticResources().atCommonLocations()).permitAll()
                .anyRequest().permitAll()
            )
            .oauth2Login(oauth2 -> oauth2
                .authorizationEndpoint(endpoint -> endpoint
                    .authorizationRequestResolver(
                        customAuthorizationRequestResolver(clientRegistrationRepository)
                    )
                )
                .successHandler(successHandler)
            )
            .requestCache(rc -> rc.requestCache(
                new org.springframework.security.web.savedrequest.HttpSessionRequestCache()
            ))
            .logout(Customizer.withDefaults());

        // 這條鏈不要加 jwtFilter
        return http.build();
    }

    // ---------------------------
    // Chain #2：其餘 API（掛 JWT 濾器）
    // ---------------------------
    @Bean
    @Order(2)
    public SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/**")
            .cors(c -> c.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
            .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) 
            )
            .csrf(cs -> cs.disable())
            .authorizeHttpRequests(auth -> auth
            // 開放的 API
            .requestMatchers(
                "/api/auth/send-code",
                "/api/auth/verify-code",
                "/api/auth/logout",
                "/api/logout"
            ).permitAll()
            .requestMatchers(HttpMethod.GET,
                "/api/meetings/*",
                "/api/meetings/*/slot-stats"
            ).permitAll()

            // 需要登入的 API（你要保護的）
            .requestMatchers(HttpMethod.POST,
                "/api/meetings/*/selections",
                "/api/meetings/*/notify"
            ).authenticated()

            // 視需求：Zoom/Calendar 是否要登入
            .requestMatchers("/api/zoom/**").authenticated()

            .anyRequest().permitAll()
        )
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

    return http.build();
}

    // 自訂 OAuth2 Authorization Request：強制每次選帳號
    private OAuth2AuthorizationRequestResolver customAuthorizationRequestResolver(
            ClientRegistrationRepository clientRegistrationRepository) {

        DefaultOAuth2AuthorizationRequestResolver defaultResolver =
                new DefaultOAuth2AuthorizationRequestResolver(
                        clientRegistrationRepository, "/oauth2/authorization");

        return new OAuth2AuthorizationRequestResolver() {
            @Override
            public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
                OAuth2AuthorizationRequest original = defaultResolver.resolve(request);
                return customize(original);
            }

            @Override
            public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
                OAuth2AuthorizationRequest original = defaultResolver.resolve(request, clientRegistrationId);
                return customize(original);
            }

            private OAuth2AuthorizationRequest customize(OAuth2AuthorizationRequest original) {
                if (original == null) return null;
                Map<String, Object> extra = new HashMap<>(original.getAdditionalParameters());
                extra.put("prompt", "select_account");
                extra.put("include_granted_scopes", "false");
                return OAuth2AuthorizationRequest.from(original)
                        .additionalParameters(extra)
                        .build();
            }
        };
    }

    // CORS
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOriginPatterns(Arrays.asList(
            "http://localhost:3000",
            "https://easymeet-frontend.onrender.com"
        ));
        cfg.setAllowedMethods(Arrays.asList("GET","POST","PUT","DELETE","OPTIONS"));
        cfg.setAllowedHeaders(Arrays.asList("*"));
        cfg.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}
