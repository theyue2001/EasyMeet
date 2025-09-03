package com.example.demo;

//匯入處理 HTTP 請求與回應的類別。
import com.example.demo.Util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

//匯入 Spring Security OAuth2 相關的類別，用來處理授權與登入資訊。
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;

// 匯入工具類別，像是 Map、字串編碼（UTF-8）和錯誤處理
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import jakarta.servlet.http.Cookie;



//➡️ 把這個類別標註為 Spring 管理的元件（Component），並實作 AuthenticationSuccessHandler 介面（使用者成功登入後會觸發）。
@Component
public class CustomOAuth2SuccessHandler implements AuthenticationSuccessHandler {

    //➡️ 宣告兩個必要的服務：
    //JwtUtil: 用來產生 JWT 的工具類。
    //OAuth2AuthorizedClientService: 用來取得 OAuth2 授權客戶端資訊（例如 Access Token）。
    private final JwtUtil jwtUtil;
    private final OAuth2AuthorizedClientService authorizedClientService;

    @Value("${app.frontend.url:http://localhost:3000}")
    private String frontendUrl;

    //➡️ 建構子，透過依賴注入方式（constructor injection）傳入上面兩個服務。
    //➡️ 當 Spring 建立 CustomOAuth2SuccessHandler 這個物件時，
    // 會透過這個建構子傳入 JwtUtil 和 OAuth2AuthorizedClientService，並把它們存起來給類別內部使用。
    public CustomOAuth2SuccessHandler(JwtUtil jwtUtil, OAuth2AuthorizedClientService authorizedClientService) {
        this.jwtUtil = jwtUtil;
        this.authorizedClientService = authorizedClientService;
    }

    //➡️ 當 OAuth2 認證成功時會觸發這個方法。
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException {
        //➡️ 將傳入的 Authentication 強制轉型成 OAuth2 專用的 token。
        OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
        //➡️ 從 Token 中取得登入使用者的詳細資料（email、name、圖片等）。
        OAuth2User oAuth2User = oauthToken.getPrincipal();

        //➡️ 透過 getAttribute 取得 Google 提供的使用者資訊。
        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");
        String picture = oAuth2User.getAttribute("picture");

        //➡️ 從 OAuth2 認證服務中取出已授權的客戶端資訊（包含 Access Token）。
        OAuth2AuthorizedClient client = authorizedClientService.loadAuthorizedClient(
                oauthToken.getAuthorizedClientRegistrationId(),
                oauthToken.getName());
        //➡️ 從授權的 client 物件中取得 Google 的 Access Token
        String accessToken = client.getAccessToken().getTokenValue(); // ✅ 這就是 Google Access Token

        //➡️ 把這些資訊放入 claims 中（就是 JWT 的 payload 部分）
        Map<String, Object> claims = new HashMap<>();
        claims.put("email", email);
        claims.put("name", name);
        claims.put("picture", picture);

        //claims.put("googleAccessToken", accessToken); // ✅ 重點：加進 JWT payload
        // 可選：把 accessToken 存在一個 Map 或資料庫中，以便後續查詢
        TokenStore.save(email, accessToken); // 你自己實作的記憶體暫存（見下方）！

        //➡️ 呼叫 JwtUtil 工具產生 JWT，內容是上面整理的使用者資訊。
        String jwtToken = jwtUtil.generateToken(claims);

        //➡️ 將 payload 和產生的 JWT 輸出到 console，方便除錯。
        System.out.println("JWT token payload: " + claims);
        System.out.println("Generated JWT: " + jwtToken);
        System.out.println("JWT token 是不是 null？ " + jwtToken);
        
        // 將 token 傳回前端
        //response.sendRedirect("http://localhost:3000/?jwt=" + URLEncoder.encode(jwtToken, StandardCharsets.UTF_8));

        // 建立 Cookie，並加入 response 中
        // Cookie jwtCookie = new Cookie("jwt", jwtToken);
        // jwtCookie.setHttpOnly(true); // 防止前端 JS 存取
        // jwtCookie.setSecure(true);  // 建議 production 開啟
        // jwtCookie.setPath("/");
        // jwtCookie.setMaxAge(24 * 60 * 60);
        // response.addCookie(jwtCookie);
        ResponseCookie cookie = ResponseCookie.from("jwt", jwtToken)
                .httpOnly(true)
                .secure(true)      // Render 用 HTTPS，保留 true
                .sameSite("None")  // 🚀 必須設定，否則跨網域不帶 cookie
                .path("/")
                .maxAge(24 * 60 * 60)
                .build();
        response.addHeader("Set-Cookie", cookie.toString());

        // 設定導向網址，預設首頁
        // String redirectUrl = "http://localhost:3000/";
        String redirectUrl = frontendUrl;

        if (request.getCookies() != null) {
            for (jakarta.servlet.http.Cookie c : request.getCookies()) {
                if ("redirect_uri".equals(c.getName())) {
                    redirectUrl = URLDecoder.decode(c.getValue(), StandardCharsets.UTF_8);
                    break;
                }
            }
        }
        response.sendRedirect(redirectUrl);
    }
}

