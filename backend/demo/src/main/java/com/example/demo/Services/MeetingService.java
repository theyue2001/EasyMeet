package com.example.demo.Services;

import com.example.demo.dto.MeetingDTO;
import com.example.demo.entity.*;
import com.example.demo.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MeetingService {

    private final MeetingRepository meetingRepo;
    private final ParticipantRepository participantRepo;
    private final MeetingParticipantRepository meetingParticipantRepo;

    // ✅ 你原本的 cache 保留
    private final ConcurrentHashMap<String, MeetingDTO> meetingCache = new ConcurrentHashMap<>();

    public MeetingService(MeetingRepository meetingRepo,
                          ParticipantRepository participantRepo,
                          MeetingParticipantRepository meetingParticipantRepo) {
        this.meetingRepo = meetingRepo;
        this.participantRepo = participantRepo;
        this.meetingParticipantRepo = meetingParticipantRepo;
    }

    /** 建立：DB + cache + host 寫入 meeting_participants */
    @Transactional
    public String createMeeting(MeetingDTO dto, String creatorEmail) {
        String code = UUID.randomUUID().toString().substring(0, 8);

        dto.setCreatorEmail(creatorEmail);
        dto.setTimeSlots(generateTimeSlots(dto));

        MeetingEntity entity = MeetingEntity.fromDTO(code, dto);
        meetingRepo.save(entity);

        meetingCache.put(code, dto);

        // ✅ host upsert
        upsertParticipant(creatorEmail, null);
        upsertMeetingParticipant(code, creatorEmail, "HOST", "ACCEPTED");

        return code;
    }

    /** 讀取：先 cache，沒命中才查 DB，查到回填 cache */
    @Transactional(readOnly = true)
    public MeetingDTO getMeeting(String code) {
        MeetingDTO cached = meetingCache.get(code);
        if (cached != null) return cached;

        MeetingEntity entity = meetingRepo.findById(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到會議"));

        MeetingDTO dto = entity.toDTO();
        meetingCache.put(code, dto);
        return dto;
    }

    /** ✅ 邀請參與者：寫入 participants + meeting_participants */
    @Transactional
    public void inviteParticipants(String meetingCode, List<String> emails) {
        if (emails == null) return;

        for (String emailRaw : emails) {
            if (emailRaw == null || emailRaw.isBlank()) continue;
            String email = emailRaw.trim().toLowerCase(Locale.ROOT);

            upsertParticipant(email, null);
            upsertMeetingParticipant(meetingCode, email, "PARTICIPANT", "INVITED");
        }
    }

    /** 刪除：DB + cache */
    @Transactional
    public void deleteMeeting(String code) {
        meetingRepo.deleteById(code);
        meetingCache.remove(code);
    }

    /** 我建立的會議：以 DB 為準 */
    @Transactional(readOnly = true)
    public List<Map<String, String>> getMyMeetings(String email) {
        return meetingRepo.findByCreatorEmailIgnoreCase(email).stream()
                .map(e -> Map.of(
                        "code", e.getCode(),
                        "title", e.getTitle(),
                        "startDate", e.getStartDate(),
                        "endDate", e.getEndDate()
                ))
                .toList();
    }

    // ===== helper: upsert =====
    private void upsertParticipant(String email, String name) {
        participantRepo.findById(email).orElseGet(() -> {
            ParticipantEntity p = new ParticipantEntity();
            p.setEmail(email);
            p.setName(name);
            return participantRepo.save(p);
        });
    }

    private void upsertMeetingParticipant(String meetingCode, String email, String role, String status) {
        MeetingParticipantId id = new MeetingParticipantId();
        id.setMeetingCode(meetingCode);
        id.setParticipantEmail(email);

        MeetingParticipantEntity mp = meetingParticipantRepo.findById(id).orElseGet(() -> {
            MeetingParticipantEntity x = new MeetingParticipantEntity();
            x.setId(id);
            x.setCreatedAt(java.time.OffsetDateTime.now());
            return x;
        });

        mp.setRole(role);
        mp.setInviteStatus(status);
        meetingParticipantRepo.save(mp);
    }

    // ===== slots 產生器（你原本的） =====
    private List<String> generateTimeSlots(MeetingDTO dto) {
        List<String> result = new ArrayList<>();
        LocalDate start = LocalDate.parse(dto.getStartDate());
        LocalDate end = LocalDate.parse(dto.getEndDate());
        LocalTime startTime = LocalTime.parse(dto.getStartTime());
        LocalTime endTime = LocalTime.parse(dto.getEndTime());
        int interval = dto.getInterval() != null ? dto.getInterval() : 30;

        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            for (LocalTime time = startTime; time.isBefore(endTime); time = time.plusMinutes(interval)) {
                LocalDateTime slot = LocalDateTime.of(date, time);
                result.add(slot.toString());
            }
        }
        return result;
    }
}
