package com.example.demo.Services;

import com.example.demo.dto.MeetingDTO;
import com.example.demo.entity.MeetingEntity;
import com.example.demo.repository.MeetingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MeetingService {

    private final MeetingRepository repo;

    // ✅ in-memory cache (你要保留的 Map)
    private final ConcurrentHashMap<String, MeetingDTO> meetingCache = new ConcurrentHashMap<>();

    public MeetingService(MeetingRepository repo) {
        this.repo = repo;
    }

    /** 建立：DB + cache */
    @Transactional
    public String createMeeting(MeetingDTO dto, String creatorEmail) {
        String code = UUID.randomUUID().toString().substring(0, 8);

        dto.setCreatorEmail(creatorEmail);
        dto.setTimeSlots(generateTimeSlots(dto));

        MeetingEntity entity = MeetingEntity.fromDTO(code, dto);
        repo.save(entity);

        meetingCache.put(code, dto);
        return code;
    }

    /** 讀取：先 cache，沒命中才查 DB，查到回填 cache */
    @Transactional(readOnly = true)
    public MeetingDTO getMeeting(String code) {
        MeetingDTO cached = meetingCache.get(code);
        if (cached != null) return cached;

        MeetingEntity entity = repo.findById(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到會議"));

        MeetingDTO dto = entity.toDTO();
        meetingCache.put(code, dto);
        return dto;
    }

    /** 更新不可選時段：DB + cache */
    @Transactional
    public void updateBlockedSlots(String code, Set<String> blockedSlots) {
        MeetingEntity entity = repo.findById(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到會議"));

        entity.setBlockedSlots(blockedSlots != null ? blockedSlots : new HashSet<>());
        repo.save(entity);

        MeetingDTO cached = meetingCache.get(code);
        if (cached != null) {
            cached.setBlockedSlots(entity.getBlockedSlots());
            meetingCache.put(code, cached);
        }
    }

    /** 刪除：DB + cache */
    @Transactional
    public void deleteMeeting(String code) {
        repo.deleteById(code);
        meetingCache.remove(code);
    }

    /** 我建立的會議：以 DB 為準（最穩） */
    @Transactional(readOnly = true)
    public List<Map<String, String>> getMyMeetings(String email) {
        return repo.findByCreatorEmailIgnoreCase(email).stream()
                .map(e -> Map.of(
                        "code", e.getCode(),
                        "title", e.getTitle(),
                        "startDate", e.getStartDate(),
                        "endDate", e.getEndDate()
                ))
                .toList();
    }

    // ===== 你原本的 slots 產生器 =====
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
                result.add(slot.toString());
            }
        }
        return result;
    }
}
