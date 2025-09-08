// src/main/java/com/example/demo/JwtFilter.java
package com.example.demo;

import com.example.demo.Util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Map;

@Component
public class JwtFilter extends OncePerRequestFilter {

    // 這些路徑「不做」JWT 檢查，避免把登入流程擋掉
    private static final String[] SKIP_PATH_PREFIXES = new String[] {
            "/api/auth/login/google", // 準備登入：種 redirect_uri 再導到 OAuth
            "/oauth2/",               // Spring Security OAuth2 端點
            "/login/oauth2/",         // OAuth2 callback
            "/api/auth/send-code",    // Email 送驗證碼
            "/api/auth/verify-code",  // Email 驗證
            "/api/auth/exchange",   // ✅ 建議加入：完全略過 JWT 檢查
            "/error",                 // 錯誤頁
            "/favicon.ico"            // 小圖示
            // 視需要可再加：/actuator/、/health 等
    };

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // 1) 放行 CORS 預檢
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        // 2) 白名單路徑直接放行
        String path = request.getServletPath(); // 比 request.getRequestURI() 更適合做匹配
        if (shouldSkip(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 3) 嘗試從 Header 或 Cookie 解析 JWT
        String token = resolveToken(request);

        // 3a) 沒帶 token：不要在這裡 401，交給後續 Security 規則決定
        if (!StringUtils.hasText(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // 4) 驗證並解析 claims
            Map<String, Object> claims = JwtUtil.parseToken(token);
            String email = (String) claims.get("email");

            // 5) 建立 Authentication 並放進 Security Context
            User principal = new User(email, "", Collections.emptyList());
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(principal, null, Collections.emptyList());
            // 可選：把 claims 放到 request attributes，後面 controller 若要取用會方便
            request.setAttribute("claims", claims);
            SecurityContextHolder.getContext().setAuthentication(auth);

            // 6) 繼續過濾鏈
            filterChain.doFilter(request, response);

        } catch (Exception e) {
            // 有帶 token 但非法 → 清上下文並回 401
            SecurityContextHolder.clearContext();
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        }
    }

    private boolean shouldSkip(String path) {
        if (path == null) return false;
        for (String prefix : SKIP_PATH_PREFIXES) {
            if (path.equals(prefix) || path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private String resolveToken(HttpServletRequest request) {
        // Authorization: Bearer xxx
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        // Cookie: jwt=xxx
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if ("jwt".equals(c.getName())) {
                    return c.getValue();
                }
            }
        }
        return null;
    }
}
