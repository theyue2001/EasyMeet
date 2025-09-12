package com.example.demo;

import com.example.demo.Util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Component
public class CustomOAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final JwtUtil jwtUtil;
    private final OAuth2AuthorizedClientService authorizedClientService;

    @Value("${app.frontend.url:http://localhost:3000}")
    private String frontendUrl;

    public CustomOAuth2SuccessHandler(JwtUtil jwtUtil,
                                      OAuth2AuthorizedClientService authorizedClientService) {
        this.jwtUtil = jwtUtil;
        this.authorizedClientService = authorizedClientService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {

        OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
        OAuth2User oAuth2User = oauthToken.getPrincipal();

        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");
        String picture = oAuth2User.getAttribute("picture");

        OAuth2AuthorizedClient client = authorizedClientService.loadAuthorizedClient(
                oauthToken.getAuthorizedClientRegistrationId(), oauthToken.getName());
        String accessToken = client.getAccessToken().getTokenValue();

        Map<String, Object> claims = new HashMap<>();
        claims.put("email", email);
        claims.put("name", name);
        claims.put("picture", picture);
        TokenStore.save(email, accessToken);

        String jwtToken = jwtUtil.generateToken(claims);

        boolean isProd = request.getServerName().endsWith("onrender.com");

        // ✅ 只送一次 Set-Cookie；本機 Lax / 正式 None+Secure；一律 path="/"; 不設定 domain（host-only）
        ResponseCookie jwt = ResponseCookie.from("jwt", jwtToken)
                .httpOnly(true)
                .secure(isProd)
                .sameSite(isProd ? "None" : "Lax")
                .path("/")
                .maxAge(24 * 60 * 60)
                .build();
        response.addHeader("Set-Cookie", jwt.toString());
        response.setHeader("Authorization", "Bearer " + jwtToken);

        // 讀取 redirect_uri（預設回首頁）
        String redirectUrl = frontendUrl;
        if (request.getCookies() != null) {
            for (jakarta.servlet.http.Cookie c : request.getCookies()) {
                if ("redirect_uri".equals(c.getName())) {
                    redirectUrl = URLDecoder.decode(c.getValue(), StandardCharsets.UTF_8);
                    break;
                }
            }
        }

        // ✅ 清掉 redirect_uri（同樣 host-only）
        ResponseCookie clearRedirect = ResponseCookie.from("redirect_uri", "")
                .httpOnly(true)
                .secure(isProd)
                .sameSite(isProd ? "None" : "Lax")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader("Set-Cookie", clearRedirect.toString());

        // response.sendRedirect(redirectUrl);
        String encoded = URLEncoder.encode(jwtToken, StandardCharsets.UTF_8);
        String join = redirectUrl.contains("?") ? "&" : "?";
        response.sendRedirect(redirectUrl + join + "token=" + encoded);
    }
}
