// src/main/java/com/example/demo/JwtFilter.java
package com.example.demo;

import com.example.demo.Util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    private  JwtUtil jwtUtil;

    // 白名單：登入流程等不要驗證
    private static final String[] SKIP_PATH_PREFIXES = new String[] {
            "/api/auth/login/google",
            "/oauth2/",
            "/login/oauth2/",
            "/api/auth/send-code",
            "/api/auth/verify-code",
            "/error",
            "/favicon.ico",
            // "/api/meetings",
    };

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getServletPath();
        if (shouldSkip(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = resolveToken(request);
        if (!StringUtils.hasText(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // ✅ 改：用 bean 解析（統一同一把密鑰）
            Map<String, Object> claims = jwtUtil.parseToken(token);
            String email = (String) claims.get("email");

            User principal = new User(email, "", Collections.emptyList());
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(principal, null, Collections.emptyList());
            request.setAttribute("claims", claims);
            SecurityContextHolder.getContext().setAuthentication(auth);

            filterChain.doFilter(request, response);
        } catch (Exception e) {
            SecurityContextHolder.clearContext();
            System.err.println("[JWT] parse failed, path=" + request.getServletPath() + 
                       ", msg=" + e.getClass().getSimpleName() + ": " + e.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 401 未認證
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
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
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
