package com.example.demo.controller;

import com.example.demo.Services.EmailService;
import com.example.demo.Services.MeetingService;
import com.example.demo.dto.InvitationRequestDTO;
import com.example.demo.dto.MeetingDTO;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.WebUtils;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/meetings")
@CrossOrigin
public class CreateMeetingController {

    @Autowired
    private EmailService emailService;

    @Autowired
    private com.example.demo.Util.JwtUtil jwtUtil;

    @Autowired
    private MeetingService meetingService;

    // ✅ 你原本的 selections 仍保留 in-memory
    private final Map<String, Map<String, List<String>>> selectionStorage = new ConcurrentHashMap<>();

    private String getUserEmail(Authentication authentication, HttpServletRequest request) {
        if (authentication != null && authentication.isAuthenticated()) {
            if (authentication.getPrincipal() instanceof OAuth2User oauth) {
                String email = oauth.getAttribute("email");
                if (email != null) return email;
            }
            String name = authentication.getName();
            if (name != null && name.contains("@")) return name;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                String email = jwtUtil.extractEmail(token);
                if (email != null) return email;
            } catch (Exception ignore) {}
        }

        Cookie c = WebUtils.getCookie(request, "jwt");
        if (c != null) {
            try {
                String email = jwtUtil.extractEmail(c.getValue());
                if (email != null) return email;
            } catch (Exception ignore) {}
        }
        return null;
    }

    /** ✅ 邀請：DB 記錄 + 寄信 */
    // @PostMapping("/invite")
    // public ResponseEntity<?> sendMeetingInvitations(@RequestBody InvitationRequestDTO request) {
    //     if (request.getMeetingCode() == null || request.getMeetingCode().isBlank()) {
    //         return ResponseEntity.badRequest().body("meetingCode 缺少");
    //     }
    //     if (request.getEmails() == null || request.getEmails().isEmpty()) {
    //         return ResponseEntity.badRequest().body("emails 缺少");
    //     }

    //     // 1) DB 記錄邀請名單（participants + meeting_participants）
    //     meetingService.inviteParticipants(request.getMeetingCode(), request.getEmails());

    //     // 2) 寄信
    //     for (String email : request.getEmails()) {
    //         String link = "https://easymeet-frontend.onrender.com/meeting/" + request.getMeetingCode();
    //         emailService.sendMeetingInvitation(email, link, request.getMeetingTitle());
    //     }
    //     return ResponseEntity.ok().build();
    // }

    @PostMapping("/invite")
    public void sendMeetingInvitations(@RequestBody InvitationRequestDTO request) {
        if (request.getEmails() == null) return;

        for (String email : request.getEmails()) {
            String link = "https://easymeet-frontend.onrender.com/meeting/" + request.getMeetingCode();
            emailService.sendMeetingInvitation(email, link, request.getMeetingTitle());
        }
    }

    @PostMapping
    public Map<String, String> createMeeting(@RequestBody MeetingDTO dto,
                                            Authentication authentication,
                                            HttpServletRequest request) {
        String email = getUserEmail(authentication, request);
        if (email == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登入");

        String code = meetingService.createMeeting(dto, email);
        return Map.of("code", code);
    }

    @GetMapping("/{code}")
    public MeetingDTO getMeeting(@PathVariable String code) {
        return meetingService.getMeeting(code);
    }

    /** ✅ selections：移除 blocked slot 檢查，純 in-memory 存 */
    @PostMapping("/{code}/selections")
    public ResponseEntity<?> submitSelections(@PathVariable String code,
                                             @RequestBody Map<String, Object> payload,
                                             Authentication authentication) {
        if (authentication == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("未登入");

        String displayName;
        if (authentication.getPrincipal() instanceof OAuth2User oauth2User) {
            displayName = oauth2User.getAttribute("name");
        } else {
            displayName = authentication.getName();
        }

        @SuppressWarnings("unchecked")
        List<String> selectedSlots = (List<String>) payload.getOrDefault("selectedSlots", List.of());

        selectionStorage
                .computeIfAbsent(code, k -> new ConcurrentHashMap<>())
                .put(displayName, selectedSlots);

        return ResponseEntity.ok().build();
    }

    @GetMapping("/{code}/slot-stats")
    public Map<String, Map<String, Object>> getSlotStats(@PathVariable String code) {
        Map<String, List<String>> userSelections = selectionStorage.getOrDefault(code, new HashMap<>());
        Map<String, Map<String, Object>> slotInfo = new HashMap<>();

        for (Map.Entry<String, List<String>> entry : userSelections.entrySet()) {
            String user = entry.getKey();
            List<String> slots = entry.getValue();

            for (String slot : slots) {
                slotInfo.computeIfAbsent(slot, k -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("count", 0);
                    map.put("users", new ArrayList<String>());
                    return map;
                });

                Map<String, Object> info = slotInfo.get(slot);
                int currentCount = (int) info.get("count");
                info.put("count", currentCount + 1);

                @SuppressWarnings("unchecked")
                List<String> users = (List<String>) info.get("users");
                users.add(user);
            }
        }
        return slotInfo;
    }

    @GetMapping("/my")
    public List<Map<String, String>> getMyMeetings(Authentication authentication, HttpServletRequest request) {
        String email = getUserEmail(authentication, request);
        if (email == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登入");
        return meetingService.getMyMeetings(email);
    }

    @GetMapping("/participated")
    public List<Map<String, String>> getParticipatedMeetings(Authentication authentication, HttpServletRequest request) {
        String email = getUserEmail(authentication, request);
        if (email == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登入");

        // 你目前沒實作 participated 的 DB 查詢，先維持空陣列（保守可跑）
        return new ArrayList<>();
    }

    @DeleteMapping("/{code}")
    public ResponseEntity<Void> deleteMeeting(@PathVariable String code) {
        meetingService.deleteMeeting(code);
        return ResponseEntity.noContent().build();
    }
}
