package com.example.demo.repository;

import com.example.demo.entity.MeetingParticipantEntity;
import com.example.demo.entity.MeetingParticipantId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MeetingParticipantRepository extends JpaRepository<MeetingParticipantEntity, MeetingParticipantId> {
    List<MeetingParticipantEntity> findByIdMeetingCode(String meetingCode);
    List<MeetingParticipantEntity> findByIdParticipantEmailIgnoreCase(String email);
}
