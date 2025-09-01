package com.example.demo.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;

import com.example.demo.Services.EmailService;
import com.example.demo.Services.ZoomMeetingService;
import com.example.demo.dto.ConfirmMeetingDTO;
import org.springframework.web.bind.annotation.*;

@RestController
//👉 所有 API 路徑都會以 /api/auth 開頭。
@RequestMapping("/api/meetings")
public class ConfirmMeetingController {
    
    @Autowired
    private EmailService emailService;

    @Autowired
    private ZoomMeetingService zoomMeetingService;

    @PostMapping("/{code}/notify")
    public ResponseEntity<?> sendMeetingConfirmInvitations(
            @PathVariable String code,
            @RequestBody ConfirmMeetingDTO request) {

        String link;

        switch (request.getPlatform()) {
            case "Google Meet":
                if (request.getMeetLink() == null || request.getMeetLink().isBlank()) {
                    return ResponseEntity.badRequest().body("Google Meet 會議缺少連結，請先建立事件再傳入 meetLink");
                }
                link = request.getMeetLink();
                break;
            case "Zoom":
                if (request.getMeetLink() == null || request.getMeetLink().isBlank()) {
                    try {
                        // 使用前端傳來的 start & end 算 duration
                        String startIso = request.getStartTime(); // e.g. "2025-08-22T14:00:00Z"
                        String endIso   = request.getEndTime();

                        int duration = 30; // 預設 30 分鐘
                        String joinUrl;

                        if (startIso != null && endIso != null) {
                            java.time.OffsetDateTime start = java.time.OffsetDateTime.parse(startIso);
                            java.time.OffsetDateTime end   = java.time.OffsetDateTime.parse(endIso);
                            duration = (int) java.time.Duration.between(start, end).toMinutes();

                            // Zoom 建議用 UTC，轉成 ISO 格式
                            String startTimeUtc = start.withOffsetSameInstant(java.time.ZoneOffset.UTC)
                                                    .format(java.time.format.DateTimeFormatter.ISO_INSTANT);

                            joinUrl = zoomMeetingService.createMeeting(
                                    request.getMeetingTitle(),
                                    startTimeUtc,
                                    duration
                            );
                        } else {
                            // 如果沒給 start/end，就用即時會議版本
                            joinUrl = zoomMeetingService.createMeeting(request.getMeetingTitle());
                        }

                        link = joinUrl;
                    } catch (Exception ex) {
                        return ResponseEntity.status(500).body("建立 Zoom 會議失敗: " + ex.getMessage());
                    }
                } else {
                    link = request.getMeetLink();
                }
                break;
            case "Microsoft Teams":
                link = "https://teams.microsoft.com/l/meetup-join/" + code;
                break;
            default:
                link = "http://localhost:3000/meeting/" + code;
        }

        // 信件內容（可保留給 debug）
        String content = String.format(
            "會議通知\n\n" +
            "會議主題：%s\n" +
            "主持人：%s\n" +
            "參加者：%s\n" +
            "時間：%s - %s\n" +
            "平台：%s\n" +
            "會議連結：%s\n\n" +
            "請準時參加！",
            request.getMeetingTitle(),
            request.getHost(),
            String.join(", ", request.getEmails()),
            request.getStartTime(),
            request.getEndTime(),
            request.getPlatform(),
            link
        );

        // 寄送信件
        for (String email : request.getEmails()) {
            emailService.sendMeetingConfirmInvitation(email, request, request.getMeetingTitle(), link);
        }

        return ResponseEntity.ok("通知信件已寄出");
    }
}

