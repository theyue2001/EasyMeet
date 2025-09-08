package com.example.demo;

import com.example.demo.Util.JwtUtil;
import com.example.demo.Services.OneTimeCodeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Component
public class CustomOAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(CustomOAuth2SuccessHandler.class);

    private final JwtUtil jwtUtil;
    private final OAuth2AuthorizedClientService authorizedClientService;
    private final OneTimeCodeService codeService;

    @Value("${app.frontend.url:http://localhost:3000}")
    private String frontendUrl;

    public CustomOAuth2SuccessHandler(
            JwtUtil jwtUtil,
            OAuth2AuthorizedClientService authorizedClientService,
            OneTimeCodeService codeService
    ) {
        this.jwtUtil = jwtUtil;
        this.authorizedClientService = authorizedClientService;
        this.codeService = codeService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        // 預設錯誤時導回的 URL（避免 500）
        String failRedirect = frontendUrl + "/auth/callback?error=oauth_success_handler_failed";

        try {
            OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
            OAuth2User oAuth2User = oauthToken.getPrincipal();

            String email = safeGet(oAuth2User, "email");
            String name  = safeGet(oAuth2User, "name");
            String pic   = safeGet(oAuth2User, "picture");

            // 有些環境下 client 可能為 null（本機最常見）
            OAuth2AuthorizedClient client = authorizedClientService.loadAuthorizedClient(
                    oauthToken.getAuthorizedClientRegistrationId(), oauthToken.getName());

            String accessToken = null;
            if (client != null && client.getAccessToken() != null) {
                accessToken = client.getAccessToken().getTokenValue();
                try {
                    TokenStore.save(email, accessToken); // 若你允許 null，可移除此 try/catch
                } catch (Exception ex) {
                    log.warn("TokenStore.save() 失敗（略過，不影響登入）: {}", ex.toString());
                }
            } else {
                log.warn("authorizedClient 為 null 或沒有 accessToken（本機常見），略過保存。");
            }

            Map<String, Object> claims = new HashMap<>();
            if (email != null)   claims.put("email",   email);
            if (name != null)    claims.put("name",    name);
            if (pic != null)     claims.put("picture", pic);

            String jwtToken = jwtUtil.generateToken(claims);

            boolean isProd = request.getServerName() != null
                    && request.getServerName().endsWith("onrender.com");

            // 保留你原本：在後端網域種 Cookie（桌機相容）
            ResponseCookie jwt = ResponseCookie.from("jwt", jwtToken)
                    .httpOnly(true)
                    .secure(isProd)
                    .sameSite(isProd ? "None" : "Lax")
                    .path("/")
                    .maxAge(Duration.ofDays(1))
                    .build();
            response.addHeader("Set-Cookie", jwt.toString());

            // 取登出前置的 redirect_uri（可沒有）
            String redirectUrl = frontendUrl;
            if (request.getCookies() != null) {
                for (jakarta.servlet.http.Cookie c : request.getCookies()) {
                    if ("redirect_uri".equals(c.getName())) {
                        redirectUrl = URLDecoder.decode(c.getValue(), StandardCharsets.UTF_8);
                        break;
                    }
                }
            }

            // 清掉 redirect_uri
            ResponseCookie clearRedirect = ResponseCookie.from("redirect_uri", "")
                    .httpOnly(true)
                    .secure(isProd)
                    .sameSite(isProd ? "None" : "Lax")
                    .path("/")
                    .maxAge(0)
                    .build();
            response.addHeader("Set-Cookie", clearRedirect.toString());

            // 產生一次性 code，導去前端 callback（新路線）
            String code = codeService.issue(jwtToken, 60);
            String callback = frontendUrl
                    + "/auth/callback?code=" + URLEncoder.encode(code, StandardCharsets.UTF_8)
                    + "&next=" + URLEncoder.encode(redirectUrl, StandardCharsets.UTF_8);

            response.sendRedirect(callback);

        } catch (Exception ex) {
            log.error("OAuth2 SuccessHandler 發生例外，改導回前端：", ex);
            response.sendRedirect(failRedirect);
        }
    }

    @SuppressWarnings("unchecked")
    private static String safeGet(OAuth2User user, String key) {
        try {
            Object v = user.getAttribute(key);
            return v == null ? null : String.valueOf(v);
        } catch (Exception e) {
            return null;
        }
    }
}
