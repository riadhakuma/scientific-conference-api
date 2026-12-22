package com.example.conference_api.repository;

import com.example.conference_api.entity.ConferenceRole;
import com.example.conference_api.enums.RoleType;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.UUID;

public interface ConferenceRoleRepo extends CrudRepository<ConferenceRole, UUID> {
    boolean existsByUserIdAndConferenceIdAndRole(UUID userId, UUID conferenceId, RoleType role);
    List<ConferenceRole> findByUserIdAndConferenceId(UUID userId, UUID conferenceId);

}
