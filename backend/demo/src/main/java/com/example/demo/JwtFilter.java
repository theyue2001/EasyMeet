//🔐驗證 JWT Token 是否有效，決定請求是否可以通過。
//💡如果合法，會將使用者資訊設定進 Spring Security 的「安全上下文（SecurityContextHolder）」中。
//🚫如果沒有帶 Token 或 Token 非法，就阻擋請求，回傳 401 錯誤。

package com.example.demo;

//➡ 匯入與 Servlet 有關的類別，用來處理 HTTP 請求和回應
import com.example.demo.Util.JwtUtil;

// 引入 Servlet API 相關的類別來處理 HTTP 請求與回應。
import jakarta.servlet.FilterChain;//表示過濾器的鏈，允許將請求傳遞到下一個過濾器
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest; //表示用戶的 HTTP 請求
import jakarta.servlet.http.HttpServletResponse; //表示伺服器回應

//➡ Spring Security 相關的類別來代表使用者的身份與授權資訊。
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;//表示已驗證的使用者憑證
import org.springframework.security.core.context.SecurityContextHolder;// 用來設定當前執行緒的使用者資訊（Security Context）
import org.springframework.security.core.userdetails.User;//Spring 提供的內建 UserDetails 實作
import org.springframework.stereotype.Component;

//Spring 提供的抽象類別，保證 每個請求只執行一次 filter
import org.springframework.web.filter.OncePerRequestFilter;
//處理輸入輸出例外
import java.io.IOException;
import java.util.*;

import jakarta.servlet.http.Cookie;

@Component
public class JwtFilter extends OncePerRequestFilter {

    // ✅ 登入前放行（不需驗證 JWT 的 API）
    private static final Set<String> EXCLUDE_PATHS = Set.of(
            "/api/auth/send-code",
            "/api/auth/verify-code",
            "/oauth2/authorization/google",
            "/login/oauth2/code/google",
            "/api/zoom/meetings"
    );

    // 覆寫 doFilterInternal() 方法：這是 OncePerRequestFilter 的核心方法，每次請求都會執行這裡的邏輯
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // ✅ 新增：放行 CORS 預檢（OPTIONS）
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        //取得這次請求的路徑 URI
        String path = request.getRequestURI();

        //如果目前路徑是白名單之一，就不檢查 JWT，直接放行到下一層 filter 或 controller
        if (EXCLUDE_PATHS.contains(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 處理帶有 JWT 的情況
        //String header = request.getHeader("Authorization");
        String token = extractJwtFromRequest(request);
        System.out.println("🔍 Extracted JWT: " + token);

        if (token != null) {
            try {
                // ➡ 驗證 JWT 並擷取內容
                Map<String, Object> claims = JwtUtil.parseToken(token);
                String email = (String) claims.get("email");

                // ➡ 建立 Spring Security 的驗證資訊
                User principal = new User(email, "", Collections.emptyList());
                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(principal, null, Collections.emptyList());

                // ➡ 放入 SecurityContextHolder（安全上下文）
                request.setAttribute("claims", claims);
                SecurityContextHolder.getContext().setAuthentication(authToken);

            } catch (Exception e) {
                // 🚫 Token 非法，回傳 401
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
        } else {
            // 🚫 未帶 Token，回傳 401
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        // ✅ 通過驗證，繼續處理請求
        filterChain.doFilter(request, response);
    }

    /**
     * ✅ 嘗試從 Header 或 Cookie 中取得 JWT
     */
    private String extractJwtFromRequest(HttpServletRequest request) {
        // 先從 Header 嘗試讀取
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }

        // 再從 Cookie 嘗試讀取
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("jwt".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }

        return null;
    }
}
