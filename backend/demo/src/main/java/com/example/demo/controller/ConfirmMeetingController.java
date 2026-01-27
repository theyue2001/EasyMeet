package com.example.demo.controller;

import com.example.demo.Services.EmailService;
import com.example.demo.Services.ZoomMeetingService;
import com.example.demo.dto.ConfirmMeetingDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/meetings")
public class ConfirmMeetingController {

    @Autowired
    private EmailService emailService;

    @Autowired
    private ZoomMeetingService zoomMeetingService;

    @PostMapping("/{code}/notify")
    public ResponseEntity<?> sendMeetingConfirmInvitations(@PathVariable String code,
                                                          @RequestBody ConfirmMeetingDTO request) {

        String link;

        switch (request.getPlatform()) {
            case "Google Meet" -> {
                if (request.getMeetLink() == null || request.getMeetLink().isBlank()) {
                    return ResponseEntity.badRequest().body("Google Meet 會議缺少連結，請先建立事件再傳入 meetLink");
                }
                link = request.getMeetLink();
            }
            case "Zoom" -> {
                if (request.getMeetLink() == null || request.getMeetLink().isBlank()) {
                    try {
                        String startIso = request.getStartTime();
                        String endIso = request.getEndTime();

                        int duration = 30;
                        String joinUrl;

                        if (startIso != null && endIso != null) {
                            java.time.OffsetDateTime start = java.time.OffsetDateTime.parse(startIso);
                            java.time.OffsetDateTime end = java.time.OffsetDateTime.parse(endIso);
                            duration = (int) java.time.Duration.between(start, end).toMinutes();

                            String startTimeUtc = start.withOffsetSameInstant(java.time.ZoneOffset.UTC)
                                    .format(java.time.format.DateTimeFormatter.ISO_INSTANT);

                            joinUrl = zoomMeetingService.createMeeting(request.getMeetingTitle(), startTimeUtc, duration);
                        } else {
                            joinUrl = zoomMeetingService.createMeeting(request.getMeetingTitle());
                        }

                        link = joinUrl;
                    } catch (Exception ex) {
                        return ResponseEntity.status(500).body("建立 Zoom 會議失敗: " + ex.getMessage());
                    }
                } else {
                    link = request.getMeetLink();
                }
            }
            case "Microsoft Teams" -> link = "https://teams.microsoft.com/l/meetup-join/" + code;
            default -> link = "http://localhost:3000/meeting/" + code;
        }

        for (String email : request.getEmails()) {
            emailService.sendMeetingConfirmInvitation(email, request, request.getMeetingTitle(), link);
        }

        return ResponseEntity.ok("通知信件已寄出");
    }
}
