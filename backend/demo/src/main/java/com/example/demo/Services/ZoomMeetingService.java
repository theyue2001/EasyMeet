//用 token 去呼叫 Zoom 建立會議 API
package com.example.demo.Services;

import org.springframework.http.*;
//把這個類標記成 Spring 的服務元件（Spring 會自動建立並託管它）
import org.springframework.stereotype.Service;
////老牌的 HTTP 客戶端，用來發送請求（近年也常用 WebClient）
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class ZoomMeetingService {

    //欄位與建構子注入
    private final ZoomAuthService zoomAuthService;
    //Spring 的 HTTP 工具，用來發送 REST API請求。
    private final RestTemplate restTemplate = new RestTemplate();

    public ZoomMeetingService(ZoomAuthService zoomAuthService) {
        this.zoomAuthService = zoomAuthService;
    }

    // 即時會議 (type=1)
    public String createMeeting(String topic) {
        String accessToken = zoomAuthService.getAccessToken(); // 從 ZoomAuthService 拿 token
        System.out.println("取得 Zoom Token 用來建立會議: " + accessToken); 

        //設定 Authorization header → Bearer {accessToken}
        //Zoom API 都是走 JSON，所以 Content-Type 設為 application/json
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        //組 request body（JSON 格式）
        Map<String, Object> body = new HashMap<>();
        body.put("topic", topic);
        body.put("type", 1); // 1 = 即時會議

        //把 header + body 包進去，一起送給 Zoom，這也就是HttpEntity的功能
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);


        // 送 POST 請求到 Zoom API users/me/meetings（代表對登入帳號建立會議）
        // 回傳 JSON，自動轉成 Map
        Map<String, Object> response = restTemplate.postForObject(
                "https://api.zoom.us/v2/users/me/meetings",
                request,
                Map.class
        );
        System.out.println("Zoom API 回應: " + response);
        return (String) response.get("join_url");
    }

    // 預約會議
    public String createMeeting(String topic, String startTime, int duration) {
        String accessToken = zoomAuthService.getAccessToken(); // 一樣先拿token
        System.out.println("取得 Zoom Token 用來建立會議: " + accessToken);

        //設定 Authorization header → Bearer {accessToken}
        //Zoom API 都是走 JSON，所以 Content-Type 設為 application/json
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        body.put("topic", topic);
        body.put("type", 2); // 2 = 預約會議
        body.put("start_time", startTime);
        body.put("duration", duration);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        Map<String, Object> response = restTemplate.postForObject(
                "https://api.zoom.us/v2/users/me/meetings",
                request,
                Map.class
        );

        System.out.println("Zoom API 回應: " + response);
        return (String) response.get("join_url"); // 回傳參加連結
    }
}
