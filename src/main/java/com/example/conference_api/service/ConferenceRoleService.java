package com.example.conference_api.service;

import com.example.conference_api.dto.conference.RoleAssignmentRequest;
import com.example.conference_api.dto.conference.RoleResponse;
import com.example.conference_api.enums.RoleType;
import com.example.conference_api.mapper.ConferenceMapper;
import com.example.conference_api.models.Conference;
import com.example.conference_api.models.ConferenceRole;
import com.example.conference_api.models.User;
import com.example.conference_api.repository.ConferenceRoleRepo;
import com.example.conference_api.repository.UserRepo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class ConferenceRoleService {

    private final ConferenceRoleRepo conferenceRoleRepo;
    private final ConferenceService conferenceService;
    private final UserRepo userRepo;
    private final ConferenceMapper conferenceMapper;

    public ConferenceRoleService(
            ConferenceRoleRepo conferenceRoleRepo,
            ConferenceService conferenceService,
            UserRepo userRepo,
            ConferenceMapper conferenceMapper
    ) {
        this.conferenceRoleRepo = conferenceRoleRepo;
        this.conferenceService = conferenceService;
        this.userRepo = userRepo;
        this.conferenceMapper = conferenceMapper;
    }

    @Transactional
    public RoleResponse assignRole(UUID conferenceId, RoleAssignmentRequest request) {
        Conference conference = conferenceService.findConferenceOrThrow(conferenceId);
        conferenceService.requireEditor(conferenceId);

        User targetUser = userRepo.findById(request.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (conferenceRoleRepo.existsByUserIdAndConferenceIdAndRole(targetUser.getId(), conferenceId, request.role())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User already has role " + request.role() + " in this conference"
            );
        }

        ConferenceRole conferenceRole = ConferenceRole.builder()
                .user(targetUser)
                .conference(conference)
                .role(request.role())
                .build();

        return conferenceMapper.toRoleResponse(conferenceRoleRepo.save(conferenceRole));
    }

    @Transactional
    public void revokeRole(UUID conferenceId, UUID roleId) {
        conferenceService.findConferenceOrThrow(conferenceId);
        conferenceService.requireEditor(conferenceId);

        ConferenceRole conferenceRole = conferenceRoleRepo.findById(roleId)
                .filter(role -> role.getConference().getId().equals(conferenceId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found for this conference"));

        if (conferenceRole.getRole() == RoleType.EDITOR
                && conferenceRoleRepo.countByConferenceIdAndRole(conferenceId, RoleType.EDITOR) <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot remove the last EDITOR of a conference"
            );
        }

        conferenceRoleRepo.delete(conferenceRole);
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> getRolesByConference(UUID conferenceId) {
        conferenceService.findConferenceOrThrow(conferenceId);
        return conferenceRoleRepo.findByConferenceId(conferenceId).stream()
                .map(conferenceMapper::toRoleResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> getRolesByUser(UUID userId) {
        if (!userRepo.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        return conferenceRoleRepo.findByUserId(userId).stream()
                .map(conferenceMapper::toRoleResponse)
                .toList();
    }
}
