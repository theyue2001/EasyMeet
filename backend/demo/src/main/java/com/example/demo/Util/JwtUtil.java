//把使用者資訊打包成一組「加密的字串」給前端（登入成功時用）。
//幫你從這串字串（token）解碼出使用者資訊（前端拿 token 換使用者資料時用）。
//JwtUtil 幫你「簽發、驗證與解析 JWT token」，是實現 無密碼登入系統 裡的關鍵角色

package com.example.demo.Util;

import org.springframework.stereotype.Component;

//JWT 的建構器與解析器。
import io.jsonwebtoken.Jwts;

//JWT payload 的資料容器（通常是 Map）
import io.jsonwebtoken.Claims;

//設定 JWT 使用的加密簽章演算法
import io.jsonwebtoken.SignatureAlgorithm;

//幫助產生加密用的 key
import io.jsonwebtoken.security.Keys;

import java.security.Key;//Key 是加密用的
import java.util.Date;//時間
import java.util.Map;//用來存放 token 裡的資料

@Component
public class JwtUtil {

    // 簽章用的 secret key，建議之後改為從 application.yml 或環境變數讀取
    private static final Key key = Keys.secretKeyFor(SignatureAlgorithm.HS256);

    // Token 有效期：一天（毫秒）
    private static final long EXPIRATION_TIME = 86400000;

    //這是一個靜態方法，可以讓你傳入一堆使用者資料（例如 email、名字、頭像...），產生 JWT。
    public static String generateToken(Map<String, Object> claims) {
        return Jwts.builder()
                .setClaims(claims)// 把token 放入 payload（內容）
                .setIssuedAt(new Date())// 設定簽發時間為現在
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME)) // 過期時間=現在時間+一天
                .signWith(key) // 使用金鑰簽章
                .compact();// 把整個 token「打包成一個字串」回傳。
    }

    //解析 JWT 的方法
    //傳入一組字串（token），幫你：
    //驗證簽章是不是正確的
    //解析裡面的資料出來
    public static Map<String, Object> parseToken(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)// 設定驗證簽章用的金鑰
                .build()
                .parseClaimsJws(token)// 開始解析 token
                .getBody();// 取得裡面的資料（就是 Map）
        return claims;
    }

    //從 JWT 中提取 email。
    public static String extractEmail(String token) {
        Map<String, Object> claims = parseToken(token);
        return (String) claims.get("email");
    }
}
