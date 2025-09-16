package com.example.demo.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.WebUtils;

import com.example.demo.dto.MeetingDTO;

import jakarta.servlet.http.HttpServletRequest;

import java.util.concurrent.ConcurrentHashMap;

import com.example.demo.dto.InvitationRequestDTO;
import com.example.demo.Services.EmailService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.Cookie;
@RestController
@RequestMapping("/api/meetings")
@CrossOrigin
public class CreateMeetingController {

    @Autowired
    private EmailService emailService;

    @Autowired
    private com.example.demo.Util.JwtUtil jwtUtil;

    private final Map<String, MeetingDTO> meetingStorage = new ConcurrentHashMap<>();
    private final Map<String, Map<String, List<String>>> selectionStorage = new ConcurrentHashMap<>();
    
    private String getUserEmail(Authentication authentication, HttpServletRequest request) {
        // 1) OAuth2 登入（Google）
        if (authentication != null && authentication.isAuthenticated()) {
            if (authentication.getPrincipal() instanceof OAuth2User oauth) {
                String email = oauth.getAttribute("email");
                if (email != null) return email;
            }
            String name = authentication.getName();
            if (name != null && name.contains("@")) return name;
        }

        // 2) Bearer Token（從 Authorization header）
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                String email = jwtUtil.extractEmail(token);
                if (email != null) return email;
            } catch (Exception ignore) {}
        }

        // 3) Cookie（自家 JWT）
        Cookie c = WebUtils.getCookie(request, "jwt");
        if (c != null) {
            try {
                String email = jwtUtil.extractEmail(c.getValue());
                if (email != null) return email;
            } catch (Exception ignore) {}
        }
        return null;
    }

    @PostMapping("/invite")
    public void sendMeetingInvitations(@RequestBody InvitationRequestDTO request) {
        for (String email : request.getEmails()) {
            String link = "https://easymeet-frontend.onrender.com/meeting/" + request.getMeetingCode();
            emailService.sendMeetingInvitation(email, link, request.getMeetingTitle());
        }
    }
    @PostMapping
    public Map<String, String> createMeeting(
            @RequestBody MeetingDTO dto,
            Authentication authentication,
            HttpServletRequest request) {

        String email = getUserEmail(authentication, request);
        if (email == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登入");

        String code = UUID.randomUUID().toString().substring(0, 8);
        dto.setCreatorEmail(email);                 // ★ 由後端寫入建立者
        dto.setTimeSlots(generateTimeSlots(dto));
        meetingStorage.put(code, dto);
        return Map.of("code", code);
    }


    // 工具函式：產生所有時間格子
    private List<String> generateTimeSlots(MeetingDTO dto) {
        List<String> result = new ArrayList<>();
        LocalDate start = LocalDate.parse(dto.getStartDate());
        LocalDate end = LocalDate.parse(dto.getEndDate());
        LocalTime startTime = LocalTime.parse(dto.getStartTime());
        LocalTime endTime = LocalTime.parse(dto.getEndTime());
        int interval = dto.getInterval();

        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            for (LocalTime time = startTime; time.isBefore(endTime); time = time.plusMinutes(interval)) {
                LocalDateTime slot = LocalDateTime.of(date, time);
                result.add(slot.toString()); // ISO 8601 格式
            }
        }
        return result;
    }
    
    @GetMapping("/{code}")
    public MeetingDTO getMeeting(@PathVariable String code) {
        MeetingDTO meeting = meetingStorage.get(code);
        if (meeting == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到會議");
        }
        return meeting;
    }

    // @PostMapping("/{code}/selections")
    // public void submitSelections(
    //         @PathVariable String code,
    //         @RequestBody Map<String, Object> payload,
    //         Authentication authentication) {

    //     String displayName;

    //     // 判斷是否為 OAuth2 登入
    //     if (authentication.getPrincipal() instanceof OAuth2User oauth2User) {
    //         // Google 帳號的顯示名稱
    //         displayName = oauth2User.getAttribute("name");
    //     } else {
    //         // 一般帳號直接用 username
    //         displayName = authentication.getName();
    //     }

    //     List<String> selectedSlots = (List<String>) payload.get("selectedSlots");

    //     if (!meetingStorage.containsKey(code)) {
    //         throw new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到會議");
    //     }

    //     selectionStorage
    //             .computeIfAbsent(code, k -> new ConcurrentHashMap<>())
    //             .put(displayName, selectedSlots); // ✅ 存顯示名稱
    // }
    @PostMapping("/{code}/selections")
public ResponseEntity<?> submitSelections(
        @PathVariable String code,
        @RequestBody Map<String, Object> payload,
        Authentication authentication
) {
    MeetingDTO meeting = meetingStorage.get(code);
    if (meeting == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).body("找不到會議");

    if (authentication == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("未登入");

    String displayName;
    if (authentication.getPrincipal() instanceof OAuth2User oauth2User) {
        displayName = oauth2User.getAttribute("name");
    } else {
        displayName = authentication.getName();
    }

    @SuppressWarnings("unchecked")
        List<String> selectedSlots = (List<String>) payload.getOrDefault("selectedSlots", List.of());

        Set<String> blocked = meeting.getBlockedSlots() != null ? meeting.getBlockedSlots() : Set.of();
        List<String> illegal = selectedSlots.stream().filter(blocked::contains).toList();
        if (!illegal.isEmpty()) {
            return ResponseEntity.badRequest().body("包含不可選時段：" + illegal);
        }

        selectionStorage
                .computeIfAbsent(code, k -> new ConcurrentHashMap<>())
                .put(displayName, selectedSlots);

        return ResponseEntity.ok().build();
    }

    // 小 DTO
    static class BlockedSlotsDTO {
        private List<String> blockedSlots;
        public List<String> getBlockedSlots() { return blockedSlots; }
        public void setBlockedSlots(List<String> blockedSlots) { this.blockedSlots = blockedSlots; }
    }

    @PostMapping("/{code}/blocked-slots")
    public ResponseEntity<?> updateBlockedSlots(
            @PathVariable String code,
            @RequestBody BlockedSlotsDTO body,
            Authentication authentication,
            HttpServletRequest request
    ) {
        MeetingDTO meeting = meetingStorage.get(code);
        if (meeting == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).body("找不到會議");

        String email = getUserEmail(authentication, request);
        if (email == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("未登入");
        if (!email.equalsIgnoreCase(meeting.getCreatorEmail()))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("只有建立者可以設定不可時段");

        Set<String> incoming = new HashSet<>(Optional.ofNullable(body.getBlockedSlots()).orElse(List.of()));
        meeting.setBlockedSlots(incoming); // 覆蓋保存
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
                // 更新人數
                int currentCount = (int) info.get("count");
                info.put("count", currentCount + 1);

                // 加入使用者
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

        List<Map<String, String>> result = new ArrayList<>();
        meetingStorage.forEach((code, dto) -> {
            if (email.equals(dto.getCreatorEmail())) {
                result.add(Map.of(
                    "code", code,
                    "title", dto.getTitle(),
                    "startDate", dto.getStartDate(),
                    "endDate", dto.getEndDate()
                ));
            }
        });
        return result;
    }

    @GetMapping("/participated")
    public List<Map<String, String>> getParticipatedMeetings(Authentication authentication, HttpServletRequest request) {
        String email = getUserEmail(authentication, request);
        if (email == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登入");

        List<Map<String, String>> result = new ArrayList<>();
        meetingStorage.forEach((code, dto) -> {
            List<String> invited = dto.getInvitedEmails();
            if (!email.equals(dto.getCreatorEmail()) &&
                invited != null && invited.contains(email)) {
                result.add(Map.of(
                    "code", code,
                    "title", dto.getTitle(),
                    "startDate", dto.getStartDate(),
                    "endDate", dto.getEndDate()
                ));
            }
        });
        return result;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMeeting(@PathVariable String id) {
        MeetingDTO removed = meetingStorage.remove(id); // 這裡的 meetings 是 ConcurrentHashMap
        if (removed != null) {
            return ResponseEntity.noContent().build(); // 204 刪除成功
        } else {
            return ResponseEntity.notFound().build(); // 404 找不到此會議
        }
    }
}