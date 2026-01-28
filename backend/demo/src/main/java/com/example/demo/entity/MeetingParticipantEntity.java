package com.example.demo.entity;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "meeting_participants")
public class MeetingParticipantEntity {

    @EmbeddedId
    private MeetingParticipantId id;

    @Column(length = 20, nullable = false)
    private String role; // HOST / PARTICIPANT

    @Column(name = "invite_status", length = 20, nullable = false)
    private String inviteStatus; // INVITED / ACCEPTED / DECLINED

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public MeetingParticipantId getId() { return id; }
    public void setId(MeetingParticipantId id) { this.id = id; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getInviteStatus() { return inviteStatus; }
    public void setInviteStatus(String inviteStatus) { this.inviteStatus = inviteStatus; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
