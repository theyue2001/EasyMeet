package com.example.demo.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(
        name = "participant_availability",
        uniqueConstraints = @UniqueConstraint(columnNames = {"meeting_code", "participant_email", "slot"})
)
public class ParticipantAvailabilityEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="meeting_code", length = 16, nullable = false)
    private String meetingCode;

    // 用 FK 連 participants(email)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_email", referencedColumnName = "email", nullable = false)
    private ParticipantEntity participant;

    @Column(name="slot", nullable = false)
    private String slot;

    @Column(name="created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public ParticipantAvailabilityEntity() {}

    public ParticipantAvailabilityEntity(String meetingCode, ParticipantEntity participant, String slot) {
        this.meetingCode = meetingCode;
        this.participant = participant;
        this.slot = slot;
        this.createdAt = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public String getMeetingCode() { return meetingCode; }
    public ParticipantEntity getParticipant() { return participant; }
    public String getSlot() { return slot; }
    public OffsetDateTime getCreatedAt() { return createdAt; }

    public void setMeetingCode(String meetingCode) { this.meetingCode = meetingCode; }
    public void setParticipant(ParticipantEntity participant) { this.participant = participant; }
    public void setSlot(String slot) { this.slot = slot; }
}
