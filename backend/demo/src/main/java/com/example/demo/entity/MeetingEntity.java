package com.example.demo.entity;

import com.example.demo.dto.MeetingDTO;
import jakarta.persistence.*;

import java.util.*;

@Entity
@Table(name = "meetings")
public class MeetingEntity {

    @Id
    @Column(length = 16)
    private String code;

    private String title;
    private String startDate;
    private String endDate;
    private String startTime;
    private String endTime;
    private Integer interval;

    private String creatorEmail;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "meeting_time_slots", joinColumns = @JoinColumn(name = "meeting_code"))
    @Column(name = "slot")
    private List<String> timeSlots = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "meeting_blocked_slots", joinColumns = @JoinColumn(name = "meeting_code"))
    @Column(name = "blocked_slot")
    private Set<String> blockedSlots = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "meeting_invited_emails", joinColumns = @JoinColumn(name = "meeting_code"))
    @Column(name = "email")
    private List<String> invitedEmails = new ArrayList<>();

    // ===== mapper =====
    public static MeetingEntity fromDTO(String code, MeetingDTO dto) {
        MeetingEntity e = new MeetingEntity();
        e.code = code;
        e.title = dto.getTitle();
        e.startDate = dto.getStartDate();
        e.endDate = dto.getEndDate();
        e.startTime = dto.getStartTime();
        e.endTime = dto.getEndTime();
        e.interval = dto.getInterval();
        e.creatorEmail = dto.getCreatorEmail();

        e.timeSlots = dto.getTimeSlots() != null ? new ArrayList<>(dto.getTimeSlots()) : new ArrayList<>();
        e.blockedSlots = dto.getBlockedSlots() != null ? new HashSet<>(dto.getBlockedSlots()) : new HashSet<>();
        e.invitedEmails = dto.getInvitedEmails() != null ? new ArrayList<>(dto.getInvitedEmails()) : new ArrayList<>();

        return e;
    }

    public MeetingDTO toDTO() {
        MeetingDTO dto = new MeetingDTO();
        dto.setTitle(this.title);
        dto.setStartDate(this.startDate);
        dto.setEndDate(this.endDate);
        dto.setStartTime(this.startTime);
        dto.setEndTime(this.endTime);
        dto.setInterval(this.interval != null ? this.interval : 30);

        dto.setCreatorEmail(this.creatorEmail);
        dto.setTimeSlots(this.timeSlots != null ? new ArrayList<>(this.timeSlots) : new ArrayList<>());
        dto.setBlockedSlots(this.blockedSlots != null ? new HashSet<>(this.blockedSlots) : new HashSet<>());
        dto.setInvitedEmails(this.invitedEmails != null ? new ArrayList<>(this.invitedEmails) : new ArrayList<>());

        // 你原本的 invitees 欄位目前沒有用到 DB，就先不存（或之後再擴充）
        return dto;
    }

    // ===== getters/setters =====
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }

    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public Integer getInterval() { return interval; }
    public void setInterval(Integer interval) { this.interval = interval; }

    public String getCreatorEmail() { return creatorEmail; }
    public void setCreatorEmail(String creatorEmail) { this.creatorEmail = creatorEmail; }

    public List<String> getTimeSlots() { return timeSlots; }
    public void setTimeSlots(List<String> timeSlots) { this.timeSlots = timeSlots; }

    public Set<String> getBlockedSlots() { return blockedSlots; }
    public void setBlockedSlots(Set<String> blockedSlots) { this.blockedSlots = blockedSlots; }

    public List<String> getInvitedEmails() { return invitedEmails; }
    public void setInvitedEmails(List<String> invitedEmails) { this.invitedEmails = invitedEmails; }
}
