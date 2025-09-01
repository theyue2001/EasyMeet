//跟前端按鈕溝通

package com.example.demo.controller;

import com.example.demo.Services.ZoomMeetingService;
//MeetingDTO 用來接前端 JSON
import com.example.demo.dto.MeetingDTO;

//包裝 HTTP 回應（狀態碼＋body），比直接回傳物件更可控
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

//Map / HashMap：用來接/組 JSON
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/zoom")
public class ZoomMeetingController {

    private final ZoomMeetingService zoomMeetingService;

    //建構子注入依賴
    public ZoomMeetingController(ZoomMeetingService zoomMeetingService) {
        this.zoomMeetingService = zoomMeetingService;
    }

    @PostMapping("/meetings")
    //Spring 會自動把 JSON 映射到 MeetingDTO
    public ResponseEntity<?> createMeeting(@RequestBody MeetingDTO request) {
        try {
            System.out.println("收到前端請求: " + request);

            //決定會議主題（Zoom API 叫 topic）。若沒傳就用預設 "Meeting"
            String topic = (request.getTitle() != null) ? request.getTitle() : "Meeting";

            //從 DTO 擷取開始/結束時間的字串來源
            String startStr = request.getStartDate() != null ? request.getStartDate() : request.getStartTime();
            String endStr   = request.getEndDate() != null ? request.getEndDate() : request.getEndTime();

            //先給一個預設會議長度，並用 null 表示「尚未決定是否為預約會議」
            int duration = 30; // 預設 30 分鐘
            String startTimeUtc = null;

            if (startStr != null && endStr != null) {
                try {
                    //Zoom 的預約會議需要 start_time（UTC）與 duration（分鐘）。這裡把兩個輸入時間換算成 Zoom 需要的格式與數值。
                    OffsetDateTime start = OffsetDateTime.parse(startStr);
                    OffsetDateTime end   = OffsetDateTime.parse(endStr);
                    duration = (int) Duration.between(start, end).toMinutes(); //Duration.between 算出長度（分鐘）

                    //把開始時間轉換到 UTC 同一瞬間，再格式化成 2025-08-25T02:00:00Z 這種標準字串
                    startTimeUtc = start.withOffsetSameInstant(ZoneOffset.UTC)
                                        .format(DateTimeFormatter.ISO_INSTANT);
                } catch (Exception parseEx) {
                    System.err.println("時間格式錯誤: " + parseEx.getMessage());
                }
            }

            System.out.println("開始建立 Zoom 會議: topic=" + topic +
                    ", start=" + startTimeUtc +
                    ", duration=" + duration);

            String joinUrl = (startTimeUtc != null)
                    ? zoomMeetingService.createMeeting(topic, startTimeUtc, duration) //預約會議
                    : zoomMeetingService.createMeeting(topic); // 即時會議

            System.out.println("Zoom 會議建立成功, join_url=" + joinUrl);


            //組裝資料回傳給前端的 JSON：會議加入連結、原請求的受邀名單與建立者
            Map<String, Object> resp = new HashMap<>();
            resp.put("join_url", joinUrl);
            resp.put("emails", request.getInvitedEmails()); // 方便後續寄邀請
            resp.put("creator", request.getCreatorEmail());

            return ResponseEntity.ok(resp);

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> err = new HashMap<>();
            err.put("error", e.getMessage());
            return ResponseEntity.status(500).body(err);
        }
    }
}
