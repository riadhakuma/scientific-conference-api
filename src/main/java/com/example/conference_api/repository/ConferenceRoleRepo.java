package com.example.conference_api.repository;

import com.example.conference_api.models.ConferenceRole;
import com.example.conference_api.enums.RoleType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConferenceRoleRepo extends JpaRepository<ConferenceRole, UUID> {
    boolean existsByUserIdAndConferenceIdAndRole(UUID userId, UUID conferenceId, RoleType role);
    List<ConferenceRole> findByUserIdAndConferenceId(UUID userId, UUID conferenceId);
    List<ConferenceRole> findByConferenceId(UUID conferenceId);
    List<ConferenceRole> findByUserId(UUID userId);
    long countByConferenceIdAndRole(UUID conferenceId, RoleType role);
}
