package com.example.demo.controller;

import com.example.demo.Services.EmailService;
import com.example.demo.Util.JwtUtil;
import com.example.demo.dto.EmailRequestDTO;
import com.example.demo.dto.VerifyRequestDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(
        origins = {
                "http://localhost:3000",
                "https://easymeet-frontend.onrender.com"
        },
        allowCredentials = "true"
)
public class AuthController {

    @Autowired
    private EmailService emailService;

    @Autowired
    private JwtUtil jwtUtil; // 🔴 注入 bean，之後一律用它

    private final Map<String, String> verificationCodes = new ConcurrentHashMap<>();

    @Value("${app.frontend.url:http://localhost:3000}")
    private String frontendUrl;

    private static final Set<String> ALLOWED_HOST_SUFFIXES = Set.of(
            "localhost", "127.0.0.1", "onrender.com"
    );

    // ✅ 先種 redirect_uri → 再 302 到 OAuth 入口
    @GetMapping("/login/google")
    public void loginGoogle(@RequestParam(value = "redirect_uri", required = false) String redirectUri,
                            HttpServletRequest request,
                            HttpServletResponse response) throws java.io.IOException {

        String finalRedirect = safeRedirectOrDefault(redirectUri, frontendUrl);
        boolean isProd = request.getServerName().endsWith("onrender.com");

        // ✅ host-only；本機 Lax / 正式 None+Secure；一律 path="/"
        ResponseCookie cookie = ResponseCookie.from(
                        "redirect_uri",
                        URLEncoder.encode(finalRedirect, StandardCharsets.UTF_8))
                .httpOnly(true)
                .secure(isProd)
                .sameSite(isProd ? "None" : "Lax")
                .path("/")
                .maxAge(600)
                .build();
        response.addHeader("Set-Cookie", cookie.toString());

        response.sendRedirect("/oauth2/authorization/google");
    }

    // ✅ API1：寄送驗證碼
    // @PostMapping("/send-code")
    // public void sendCode(@RequestBody EmailRequestDTO request) {
    //     String email = request.getEmail();
    //     String code = generateCode();
    //     emailService.sendVerificationCode(email, code);
    //     verificationCodes.put(email, code);
    // }

    @PostMapping("/send-code")
    public ResponseEntity<Map<String, Object>> sendCode(@RequestBody EmailRequestDTO request) {
        String email = request.getEmail();
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "code", "EMAIL_REQUIRED"));
        }

        String code = generateCode();

        try {
            emailService.sendVerificationCode(email, code); // ← 實際寄出（Resend）
            verificationCodes.put(email, code);             // ← 寄成功才記
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of("ok", true, "message", "verification email sent"));
        } catch (IllegalStateException e) { // 沒設 RESEND_API_KEY
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("ok", false, "code", "MAIL_NOT_CONFIGURED", "error", e.getMessage()));
        } catch (Exception e) {              // Resend 回錯或其他失敗
            String msg = (e.getMessage() == null) ? e.getClass().getSimpleName() : e.getMessage();
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("ok", false, "code", "MAIL_SEND_FAILED", "error", msg));
        }
    }

    // ✅ API2：驗證碼登入，簽發 JWT 並以 Cookie 回傳（分流）
   @PostMapping("/verify-code")
    public Map<String, Object> verifyCode(@RequestBody VerifyRequestDTO requestDto,
                                          HttpServletRequest request,
                                          HttpServletResponse httpResponse) {
        String email = requestDto.getEmail();
        String inputCode = requestDto.getCode();
        String storedCode = verificationCodes.get(email);

        Map<String, Object> response = new HashMap<>();

        if (storedCode != null && storedCode.equals(inputCode)) {
            verificationCodes.remove(email);

            Map<String, Object> claims = new HashMap<>();
            claims.put("email", email);
            String encodedEmail = URLEncoder.encode(email, StandardCharsets.UTF_8);
            claims.put("picture", "https://api.dicebear.com/6.x/initials/svg?seed=" + encodedEmail);
            claims.put("name", email.split("@")[0]);
            claims.put("isGoogleUser", email.endsWith("@gmail.com"));

            // 🔴 改成用 bean 產生
            String token = jwtUtil.generateToken(claims);

            addJwtCookie(request, httpResponse, token, 24 * 60 * 60);

            response.put("success", true);
            response.put("user", claims);
            response.put("token", token);
            return response;
        }

        response.put("success", false);
        response.put("error", "驗證失敗");
        return response;
    }

    // ✅ API3：讀取使用者資訊（支援 Cookie 或 Authorization Bearer）
   @GetMapping("/user-info")
    public ResponseEntity<Map<String, Object>> getUserInfo(
            @CookieValue(value = "jwt", required = false) String jwtCookie,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        String token = null;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        } else if (jwtCookie != null) {
            token = jwtCookie;
        }
        if (token == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            // 🔴 改成用 bean 解析
            Map<String, Object> claims = jwtUtil.parseToken(token);

            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("email", claims.get("email"));
            userInfo.put("picture", claims.get("picture"));
            userInfo.put("name", claims.get("name"));
            userInfo.put("isGoogleUser", claims.get("isGoogleUser"));
            return ResponseEntity.ok(userInfo);
        } catch (Exception e) {
            // 解析失敗一律回 401，比 403 更合理
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        clearCookie(request, response, "jwt");
        clearCookie(request, response, "JSESSIONID");
        return ResponseEntity.noContent().build();
    }

    // ===== Helpers =====

    private String generateCode() {
        return String.valueOf((int) ((Math.random() * 900000) + 100000)); // 6 位數
    }

    // 分流設定 JWT Cookie（本機 / 正式）— host-only + path="/"
    private void addJwtCookie(HttpServletRequest req, HttpServletResponse res, String value, long maxAgeSeconds) {
        boolean isProd = req.getServerName().endsWith("onrender.com");
        ResponseCookie cookie = ResponseCookie.from("jwt", value == null ? "" : value)
                .httpOnly(true)
                .secure(isProd)
                .sameSite(isProd ? "None" : "Lax")
                .path("/")
                .maxAge(maxAgeSeconds)
                .build();
        res.addHeader("Set-Cookie", cookie.toString());
    }

    // 分流清除 Cookie（本機 / 正式）— host-only + path="/"
    private void clearCookie(HttpServletRequest req, HttpServletResponse res, String name) {
        boolean isProd = req.getServerName().endsWith("onrender.com");
        ResponseCookie cookie = ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(isProd)
                .sameSite(isProd ? "None" : "Lax")
                .path("/")
                .maxAge(0)
                .build();
        res.addHeader("Set-Cookie", cookie.toString());
    }

    private String safeRedirectOrDefault(String candidate, String fallback) {
        if (candidate == null || candidate.isBlank()) return fallback;
        try {
            URI uri = URI.create(candidate);
            String host = uri.getHost();
            if (host == null) return fallback;
            boolean ok = ALLOWED_HOST_SUFFIXES.stream().anyMatch(host::endsWith);
            return ok ? candidate : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }
}
