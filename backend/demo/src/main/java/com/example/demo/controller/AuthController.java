//這個 AuthController 控制器的整體目標是：
//讓前端使用者「用 email 登入」，不需要密碼，而是用「一次性驗證碼」的方式。

package com.example.demo.controller;

import com.example.demo.dto.EmailRequestDTO;
import com.example.demo.dto.VerifyRequestDTO;

//👉 匯入 @Autowired 功能，它能幫我們自動產生 EmailService 的物件。
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;

//👉 匯入處理 HTTP 請求用的註解，如 @PostMapping, @RequestBody 等等。
import org.springframework.web.bind.annotation.*;

import com.example.demo.Services.EmailService;
//👉 匯入 JwtUtil 類別，產生與解碼 JWT token 用的。
import com.example.demo.Util.JwtUtil;

//👉 匯入一種丟出錯誤（例如帳號驗證錯誤）用的例外類型。
import org.springframework.web.server.ResponseStatusException;

//匯入 HttpStatus，它定義了所有常見的 HTTP 狀態碼
//（例如 200 OK、401 Unauthorized、404 Not Found…），讓你在回應時不需要寫死數字，而是用語意化的表示方式。
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;

//儲存驗證碼
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;
import jakarta.servlet.http.Cookie;
import org.springframework.http.ResponseEntity;

//👉 負責處理「登入驗證」的 REST API 控制器，回傳 JSON。
@RestController
//👉 所有 API 路徑都會以 /api/auth 開頭。
@RequestMapping("/api/auth" )
//👉 允許跨網域請求（CORS），任何前端網域都能呼叫這些 API。
@CrossOrigin(
  origins = {
    "http://localhost:3000",
    "https://easymeet-frontend.onrender.com"
  },
  allowCredentials = "true"
)
public class AuthController {

    //👉 自動注入 EmailService。
    @Autowired
    private EmailService emailService;

    // 👉 建立一個「記憶體中的字典」，把 email 當作 key、驗證碼當作 value 暫存。存在 verificationCodes（⚠️ 重開 server 就會清空。）
    private final Map<String, String> verificationCodes = new ConcurrentHashMap<>();


    //✅ API1：傳送驗證碼
    @PostMapping("/send-code")
    public void sendCode(@RequestBody EmailRequestDTO request) {
        //👉 從 JSON 裡取出 email 字串。
        String email = request.getEmail();
        //👉 呼叫下面的函式產生一組隨機六位數。
        String code = generateCode(); // 產生 6 位驗證碼
        emailService.sendVerificationCode(email, code); // 用 EmailService 把驗證碼寄出
        verificationCodes.put(email, code); // 把 email 和 code 存到 Map 裡，待會驗證時用
    }


      //✅ API2：「驗證使用者輸入的驗證碼」並「發送 JWT token 作為登入憑證」
    @PostMapping("/verify-code")
    public Map<String, Object> verifyCode(@RequestBody VerifyRequestDTO request,
                                        HttpServletResponse httpResponse) {
        String email = request.getEmail();
        String inputCode = request.getCode();
        String storedCode = verificationCodes.get(email);

        Map<String, Object> response = new HashMap<>();

        if (storedCode != null && storedCode.equals(inputCode)) {
            verificationCodes.remove(email);

            Map<String, Object> claims = new HashMap<>();
            claims.put("email", email);
            String encodedEmail = java.net.URLEncoder.encode(email, java.nio.charset.StandardCharsets.UTF_8);
            claims.put("picture", "https://api.dicebear.com/6.x/initials/svg?seed=" + encodedEmail);
            claims.put("name", email.split("@")[0]);
            claims.put("isGoogleUser", email.endsWith("@gmail.com"));

            String token = JwtUtil.generateToken(claims);

            // Cookie cookie = new Cookie("jwt", token);
            // cookie.setHttpOnly(true);
            // cookie.setSecure(true); // production 建議 true
            // cookie.setPath("/");
            // cookie.setMaxAge(24 * 60 * 60);
            // httpResponse.addCookie(cookie);
            ResponseCookie cookie = ResponseCookie.from("jwt", token)
                    .httpOnly(true)
                    .secure(true)
                    .sameSite("None")
                    .path("/")
                    .maxAge(24 * 60 * 60)
                    .build();
            httpResponse.addHeader("Set-Cookie", cookie.toString());

            response.put("success", true);
            response.put("user", claims);
            return response;
        }

        response.put("success", false);
        response.put("error", "驗證失敗");
        return response;
    }



    //✅ API3：查看使用者資訊
    //✅ 前端送來一個 token，這邊會解碼，並回傳該用戶的基本資料。
    // @GetMapping("/user-info")
    // public Map<String, Object> getUserInfo(@RequestHeader("Authorization") String authHeader) {
    //     if (authHeader != null && authHeader.startsWith("Bearer ")) {
    //         String token = authHeader.substring(7);// 去掉 "Bearer " 開頭
    //         Map<String, Object> claims = JwtUtil.parseToken(token); // 用 JwtUtil 解碼 token

    //         Map<String, Object> userInfo = new HashMap<>();
    //         userInfo.put("email", claims.get("email"));
    //         userInfo.put("picture", claims.get("picture"));
    //         userInfo.put("name", claims.get("name"));
    //         userInfo.put("isGoogleUser", claims.get("isGoogleUser"));

    //         return userInfo;
    //     }
    //     // 若沒有 token 或錯誤格式
    //     throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing or invalid token");
    // }
    @GetMapping("/user-info")
    public Map<String, Object> getUserInfo(
            @CookieValue(value = "jwt", required = false) String jwtCookie,  // ① 多讀 cookie
            @RequestHeader(value = "Authorization", required = false) String authHeader) { // ② header 也保留

        String token = null;

        // ③ 先檢查 Authorization header
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }
        // ④ 如果 header 沒有，就退而求其次，從 cookie 拿
        else if (jwtCookie != null) {
            token = jwtCookie;
        }

        if (token == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing or invalid token");
        }

        Map<String, Object> claims = JwtUtil.parseToken(token);

        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("email", claims.get("email"));
        userInfo.put("picture", claims.get("picture"));
        userInfo.put("name", claims.get("name"));
        userInfo.put("isGoogleUser", claims.get("isGoogleUser"));

        return userInfo;
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        Cookie cookie = new Cookie("jwt", null); // 名稱要對應 jwt
        cookie.setHttpOnly(true);
        cookie.setSecure(true); // ⚠️ 若在本機測試，必須使用 https://localhost 才會生效
        cookie.setPath("/");
        cookie.setMaxAge(0); // 立即過期，瀏覽器會刪除
        response.addCookie(cookie);
        return ResponseEntity.ok().build();
    }

    //驗證碼產生器
    private String generateCode() {
        return String.valueOf((int)((Math.random() * 900000) + 100000)); // 產生 6 位數
    }
}
