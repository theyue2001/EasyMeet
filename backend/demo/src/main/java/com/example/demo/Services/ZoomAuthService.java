// Zoom Access Token 取得器＋快取器。
// 任何需要呼叫 Zoom API 的地方，都先經過它拿到 token。

package com.example.demo.Services;

//用來把設定檔（application.properties)裡的值注入到欄位
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
//把這個類標記成 Spring 的服務元件（Spring 會自動建立並託管它）
import org.springframework.stereotype.Service;
//老牌的 HTTP 客戶端，用來發送請求（近年也常用 WebClient）
import org.springframework.web.client.RestTemplate;

//做字串編碼與 Base64 編碼（用於 Basic Auth）
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

@Service
public class ZoomAuthService {

    @Value("${zoom.account-id}")
    private String accountId;

    @Value("${zoom.client-id}")
    private String clientId;

    @Value("${zoom.client-secret}")
    private String clientSecret;

    @Value("${zoom.token-uri}")
    private String tokenUri;

    //把最近拿到的 access token 記起來，避免每次都打 Zoom 伺服器
    private String cachedToken;
    //存「絕對時間戳（毫秒）」表示 token 何時過期（現在時間一過就視為不能用）
    private long tokenExpireTime;

    public String getAccessToken() {

        //快速檢查設定是否有正確注入
        System.out.println("AccountId=" + accountId);
        System.out.println("ClientId=" + clientId);
        System.out.println("ClientSecret length=" + (clientSecret != null ? clientSecret.length() : 0));

        //若token 仍未過期就直接回傳，省一次 HTTP 呼叫 → 提升效能、減少延遲與 API 配額消耗。
        if (cachedToken != null && System.currentTimeMillis() < tokenExpireTime) {
            return cachedToken;
        }

        //Spring 的 HTTP 工具，用來發送 REST API請求。
        RestTemplate restTemplate = new RestTemplate();

        // 組 Basic Auth 標頭，Zoom 的「Server-to-Server OAuth」要求用 Basic Auth。
        String auth = clientId + ":" + clientSecret;
        String encodedAuth = Base64.getEncoder()
                .encodeToString(auth.getBytes(StandardCharsets.UTF_8));

        //設定 HTTP Headers
        HttpHeaders headers = new HttpHeaders();
        //帶上 clientId/clientSecret 的驗證資訊。
        headers.set("Authorization", "Basic " + encodedAuth);
        //Content-Type 要設成 application/x-www-form-urlencoded，Zoom 才會接受。
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        System.out.println("Basic Auth header = Basic " + encodedAuth);
        
        //組請求
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED); //這行必須

        //包裝 request header 和 body。這裡沒有 body，所以用 Void。
        HttpEntity<Void> request = new HttpEntity<>(headers);
        //URL 上加上 grant_type=account_credentials&account_id=...，Zoom 要求的 OAuth 參數。
        String url = tokenUri + "?grant_type=account_credentials&account_id=" + accountId;


        //發送請求
        ResponseEntity<Map> response = restTemplate.exchange(
                url, HttpMethod.POST, request, Map.class); //回應內容會自動轉成 Map（因為 Zoom 回傳 JSON）

        //解析回應，檢查回傳的 JSON 有沒有 access_token，若沒有則丟例外
        Map<String, Object> respBody = response.getBody();
        if (respBody == null || !respBody.containsKey("access_token")) {
            throw new RuntimeException("Failed to retrieve Zoom access token: " + respBody);
        }

        //存快取與過期時間
        cachedToken = (String) respBody.get("access_token");
        Number expiresIn = (Number) respBody.get("expires_in");
        tokenExpireTime = System.currentTimeMillis() + (expiresIn.longValue() * 1000L);

        // 🔑 打印出來
        System.out.println("Zoom Access Token: " + cachedToken);
        System.out.println("Token expires in: " + expiresIn + " seconds");
        if (respBody.containsKey("scope")) {
            System.out.println("Zoom Token Scopes = " + respBody.get("scope"));
        }

        return cachedToken;
    }
}
