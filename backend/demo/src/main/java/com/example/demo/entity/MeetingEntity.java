package com.example.demo.entity;

import com.example.demo.dto.MeetingDTO;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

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
}
