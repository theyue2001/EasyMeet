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
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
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
    @PostMapping("/send-code")
    public void sendCode(@RequestBody EmailRequestDTO request) {
        String email = request.getEmail();
        String code = generateCode();
        emailService.sendVerificationCode(email, code);
        verificationCodes.put(email, code);
    }

    // ✅ API2：驗證碼登入，簽發 JWT 並在 JSON 中回傳
    @PostMapping("/verify-code")
    public Map<String, Object> verifyCode(@RequestBody VerifyRequestDTO requestDto) {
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

            String token = JwtUtil.generateToken(claims);

            response.put("success", true);
            response.put("user", claims);
            response.put("token", token);
            return response;
        }

        response.put("success", false);
        response.put("error", "驗證失敗");
        return response;
    }

    // ✅ API3：讀取使用者資訊（僅接受 Authorization Bearer）
    @GetMapping("/user-info")
    public Map<String, Object> getUserInfo(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing or invalid token");
        }

        String token = authHeader.substring(7);
        Map<String, Object> claims = JwtUtil.parseToken(token);

        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("email", claims.get("email"));
        userInfo.put("picture", claims.get("picture"));
        userInfo.put("name", claims.get("name"));
        userInfo.put("isGoogleUser", claims.get("isGoogleUser"));

        return userInfo;
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().build();
    }

    // ===== Helpers =====

    private String generateCode() {
        return String.valueOf((int) ((Math.random() * 900000) + 100000)); // 6 位數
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
