package com.example.demo.controller;

//用 email 當 key 存 Google Access Token。
import com.example.demo.TokenStore;

import jakarta.servlet.http.HttpServletRequest;

import org.apache.http.protocol.HTTP;
//ResponseEntity、HttpStatus、HttpHeaders、MediaType 等 HTTP 基本型別。
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
//用來對 Google Calendar API 發 HTTP 請求。
import org.springframework.web.client.RestTemplate;

//產生現在時間（UTC），給 timeMin 過濾未來/當下的事件。
import java.time.Instant;
import java.util.Map;
import java.util.List;
import java.util.UUID;

//把 Google 回傳的 JSON 轉為 Map 以便取 hangoutLink。
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/calendar")
public class CalendarController {

    // jwt 放在 claims 中 、 accessToken 放在 TokenStore 中

    @GetMapping("/events")
    //回傳 ResponseEntity<?>：讓我們能靈活回各種型別（字串、JSON 物件、錯誤訊息）。
    public ResponseEntity<?> getEvents(HttpServletRequest request) {
        Map<String, Object> claims = (Map<String, Object>) request.getAttribute("claims");
        if (claims == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("JWT 無效");
        }

        //先從claims取出email，再從 TokenStore 取得 accessToken
        String email = (String) claims.get("email");
        String accessToken = TokenStore.get(email);

        if (accessToken == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Access token 遺失或過期，請重新登入");
        }

        try {
            RestTemplate restTemplate = new RestTemplate(); //要呼叫外部 API（Google）
            HttpHeaders headers = new HttpHeaders(); //Google API 用這個來辨識你
            headers.setBearerAuth(accessToken);
            //用 HttpEntity 包 header；GET 沒 body，所以用 Void
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            String url = "https://www.googleapis.com/calendar/v3/calendars/primary/events" +
                    "?maxResults=10&orderBy=startTime&singleEvents=true&timeMin=" + Instant.now().toString();

            //restTemplate = 一個「HTTP 幫手」，可以替我們去打外部 API（像郵差）
            //.exchange(...) 的意思 = 「寄一封 HTTP 請求，換回一個回應」

            // url → 要去哪個網址（Google Calendar API 的網址）。
            // HttpMethod.GET → 用什麼 HTTP 方法（這裡是 GET）。
            // entity → 請求內容，包含 header（例如 token）。
            // String.class → 希望回來的資料轉成什麼型別（這裡要純文字 JSON）。
            // 總結 :「幫我用 GET 請求去 Google Calendar API，帶上 headers，回來的資料我先當成字串處理。」
            ResponseEntity<String> googleResponse = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);

            //把 Google 的資料回傳給前端。
            return ResponseEntity.ok(googleResponse.getBody());

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body("取得 Google 日曆失敗");
        }
    }

    @PostMapping("/events")
    public ResponseEntity<?> createEvent(
            HttpServletRequest request,
            @RequestBody Map<String, Object> body) {
        Map<String, Object> claims = (Map<String, Object>) request.getAttribute("claims");
        if (claims == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("JWT 無效");
        }

        String email = (String) claims.get("email");
        String accessToken = TokenStore.get(email);
        if (accessToken == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Access token 遺失或過期，請重新登入");
        }

        try {
            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);

            // 從 body 讀取會議資料
            String meetingTitle = (String) body.get("title");
            String startTime = (String) body.get("start");  // ISO 8601 格式
            String endTime = (String) body.get("end");
            List<String> attendees = (List<String>) body.get("emails");

            // attendees 轉換
            List<Map<String, String>> attendeeList = attendees.stream()
                    .map(addr -> Map.of("email", addr))
                    .toList();

            // Google Calendar API payload
            Map<String, Object> event = Map.of(
                    "summary", meetingTitle,
                    "start", Map.of("dateTime", startTime),
                    "end", Map.of("dateTime", endTime),
                    "attendees", attendeeList,
                    // 幫我「建立視訊會議」
                    "conferenceData", Map.of(
                            "createRequest", Map.of(
                                    "requestId", UUID.randomUUID().toString(),
                                    "conferenceSolutionKey", Map.of("type", "hangoutsMeet") //指定要用 Google Mee
                            )
                    )
            );

            //把 JSON payload + headers 包進 HttpEntity，準備送出
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(event, headers);

            //一定要在 URL 帶 conferenceDataVersion=1，否則 Google 不會處理 conferenceData 區塊（也就不會產生 Meet）
            String url = "https://www.googleapis.com/calendar/v3/calendars/primary/events?conferenceDataVersion=1";

            //對 Google 發 POST，建立事件。回傳是 JSON 字串
            ResponseEntity<String> googleResponse = restTemplate.postForEntity(url, entity, String.class);

            // 解析 JSON 字串轉map
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> responseBody = mapper.readValue(googleResponse.getBody(), Map.class);

            // 取出 Google Meet 連結
            String hangoutLink = (String) responseBody.get("hangoutLink");

            return ResponseEntity.ok(Map.of(
                    "meetLink", hangoutLink,
                    "event", responseBody
            ));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body("建立 Google Meet 會議失敗");
        }
    }
}