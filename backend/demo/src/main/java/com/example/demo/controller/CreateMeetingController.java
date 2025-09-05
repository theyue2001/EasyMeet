package com.example.demo.controller;

import com.example.demo.Services.EmailService;
import com.example.demo.InvitationRequest;
import com.example.demo.dto.MeetingDTO;
import com.example.demo.models.Meeting;
import com.example.demo.repo.MeetingRepository;

import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/meetings")
@CrossOrigin
public class CreateMeetingController {

  private final EmailService emailService;
  private final MeetingRepository repo;

  // 只保留選擇結果在記憶體（暫時）
  private final Map<String, Map<String, List<String>>> selectionStorage = new ConcurrentHashMap<>();

  public CreateMeetingController(EmailService emailService, MeetingRepository repo) {
    this.emailService = emailService;
    this.repo = repo;
  }

  @PostMapping("/invite")
  public void sendMeetingInvitations(@RequestBody InvitationRequest request) {
    for (String email : request.getEmails()) {
      String link = "https://easymeet-frontend.onrender.com/" + request.getMeetingCode();
      emailService.sendMeetingInvitation(email, link, request.getMeetingTitle());
    }
  }

  // === 建立會議：改成存 DB ===
  @PostMapping
  public Map<String, String> createMeeting(@RequestBody MeetingDTO dto, Authentication auth) {
    String code = UUID.randomUUID().toString().substring(0, 8);
    System.out.println("✅ 建立會議代碼：" + code + "，標題：" + dto.getTitle());

    // 回給前端的 timeSlots（不一定要存 DB）
    List<String> slots = generateTimeSlots(dto);
    dto.setTimeSlots(slots);

    Meeting m = new Meeting();
    m.setCode(code);
    m.setTitle(dto.getTitle());
    m.setCreatorEmail(auth != null ? auth.getName() : dto.getCreatorEmail());
    m.setStartDate(dto.getStartDate());
    m.setEndDate(dto.getEndDate());
    m.setStartTime(dto.getStartTime());
    m.setEndTime(dto.getEndTime());
    m.setIntervalMinutes(dto.getInterval());

    // 你 DTO 同時有 invitees / invitedEmails，統一走 invitedEmails，若沒填就用 invitees
    List<String> invited = dto.getInvitedEmails() != null ? dto.getInvitedEmails() : dto.getInvitees();
    if (invited != null) {
      m.setInvitedEmails(new HashSet<>(invited));
    }

    repo.save(m);
    return Map.of("code", code);
  }

  // === 讀單筆：從 DB 轉回 DTO ===
  @GetMapping("/{code}")
  public MeetingDTO getMeeting(@PathVariable String code) {
    Meeting m = repo.findById(code)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到會議"));

    MeetingDTO dto = new MeetingDTO();
    dto.setTitle(m.getTitle());
    dto.setCreatorEmail(m.getCreatorEmail());
    dto.setStartDate(m.getStartDate());
    dto.setEndDate(m.getEndDate());
    dto.setStartTime(m.getStartTime());
    dto.setEndTime(m.getEndTime());
    dto.setInterval(m.getIntervalMinutes() != null ? m.getIntervalMinutes() : 30);
    dto.setInvitedEmails(new ArrayList<>(m.getInvitedEmails()));
    dto.setTimeSlots(generateTimeSlots(dto)); // 依欄位重算 slots
    return dto;
  }

  // === 送出時段選擇：先維持記憶體（之後要也可改 DB） ===
  @PostMapping("/{code}/selections")
  public void submitSelections(
      @PathVariable String code,
      @RequestBody Map<String, Object> payload,
      Authentication authentication) {

    // 確認會議存在
    if (!repo.existsById(code)) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到會議");
    }

    String displayName;
    if (authentication != null && authentication.getPrincipal() instanceof OAuth2User oauth2User) {
      displayName = oauth2User.getAttribute("name");
    } else if (authentication != null) {
      displayName = authentication.getName();
    } else {
      displayName = "匿名使用者";
    }

    @SuppressWarnings("unchecked")
    List<String> selectedSlots = (List<String>) payload.get("selectedSlots");

    selectionStorage
        .computeIfAbsent(code, k -> new ConcurrentHashMap<>())
        .put(displayName, selectedSlots);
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

  // === 我的會議：查 DB ===
  @GetMapping("/my")
  public List<Map<String, String>> getMyMeetings(Authentication authentication) {
    String email = authentication.getName();
    return repo.findByCreatorEmail(email).stream()
        .map(m -> Map.of(
            "code", m.getCode(),
            "title", m.getTitle(),
            "startDate", String.valueOf(m.getStartDate()),
            "endDate", String.valueOf(m.getEndDate())))
        .toList();
  }

  // === 我參與的會議：查 DB ===
  @GetMapping("/participated")
  public List<Map<String, String>> getParticipatedMeetings(Authentication authentication) {
    String email = authentication.getName();
    return repo.findParticipated(email).stream()
        .map(m -> Map.of(
            "code", m.getCode(),
            "title", m.getTitle(),
            "startDate", String.valueOf(m.getStartDate()),
            "endDate", String.valueOf(m.getEndDate())))
        .toList();
  }

  // === 刪除會議：刪 DB（順手清掉暫存選擇） ===
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteMeeting(@PathVariable String id) {
    if (!repo.existsById(id)) {
      return ResponseEntity.notFound().build();
    }
    repo.deleteById(id);
    selectionStorage.remove(id);
    return ResponseEntity.noContent().build();
  }

  // 工具：產生所有時間格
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
        result.add(slot.toString()); // ISO 8601
      }
    }
    return result;
  }
}
