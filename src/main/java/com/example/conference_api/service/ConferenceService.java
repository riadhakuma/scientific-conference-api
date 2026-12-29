package com.example.conference_api.service;

import com.example.conference_api.dto.conference.ConferenceRequest;
import com.example.conference_api.dto.conference.ConferenceResponse;
import com.example.conference_api.dto.conference.ConferenceStateRequest;
import com.example.conference_api.enums.ConferenceStatus;
import com.example.conference_api.enums.RoleType;
import com.example.conference_api.mapper.ConferenceMapper;
import com.example.conference_api.models.Conference;
import com.example.conference_api.models.ConferenceRole;
import com.example.conference_api.models.User;
import com.example.conference_api.repository.ConferenceRepo;
import com.example.conference_api.repository.ConferenceRoleRepo;
import com.example.conference_api.security.CurrentUserService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class ConferenceService {

    private final ConferenceRepo conferenceRepo;
    private final ConferenceRoleRepo conferenceRoleRepo;
    private final CurrentUserService currentUserService;
    private final ConferenceMapper conferenceMapper;

    public ConferenceService(
            ConferenceRepo conferenceRepo,
            ConferenceRoleRepo conferenceRoleRepo,
            CurrentUserService currentUserService,
            ConferenceMapper conferenceMapper
    ) {
        this.conferenceRepo = conferenceRepo;
        this.conferenceRoleRepo = conferenceRoleRepo;
        this.currentUserService = currentUserService;
        this.conferenceMapper = conferenceMapper;
    }

    @Transactional
    public ConferenceResponse createConference(ConferenceRequest request) {
        validateDates(request.startDate(), request.endDate());

        User creator = currentUserService.getCurrentUser();
        Conference saved = conferenceRepo.save(conferenceMapper.toEntity(request, creator));

        ConferenceRole editorRole = ConferenceRole.builder()
                .user(creator)
                .conference(saved)
                .role(RoleType.EDITOR)
                .build();
        conferenceRoleRepo.save(editorRole);

        return conferenceMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ConferenceResponse> getConferences(ConferenceStatus status, String theme) {
        String normalizedTheme = (theme != null && !theme.isBlank()) ? theme.trim() : null;

        List<Conference> conferences;
        if (status != null && normalizedTheme != null) {
            conferences = conferenceRepo.findByStatusAndTheme(status, normalizedTheme);
        } else if (status != null) {
            conferences = conferenceRepo.findByStatus(status);
        } else if (normalizedTheme != null) {
            conferences = conferenceRepo.findByTheme(normalizedTheme);
        } else {
            conferences = conferenceRepo.findAll();
        }

        return conferences.stream()
                .map(conferenceMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ConferenceResponse getConferenceById(UUID id) {
        return conferenceMapper.toResponse(findConferenceOrThrow(id));
    }

    @Transactional
    public ConferenceResponse updateConference(UUID id, ConferenceRequest request) {
        Conference conference = findConferenceOrThrow(id);
        requireEditor(id);
        validateDates(request.startDate(), request.endDate());

        conference.setTitle(request.title().trim());
        conference.setTheme(request.theme().trim());
        conference.setStartDate(request.startDate());
        conference.setEndDate(request.endDate());

        return conferenceMapper.toResponse(conferenceRepo.save(conference));
    }

    @Transactional
    public ConferenceResponse changeConferenceState(UUID id, ConferenceStateRequest request) {
        Conference conference = findConferenceOrThrow(id);
        requireEditor(id);
        validateTransition(conference.getStatus(), request.status());

        conference.setStatus(request.status());
        return conferenceMapper.toResponse(conferenceRepo.save(conference));
    }

    @Transactional
    public void deleteConference(UUID id) {
        Conference conference = findConferenceOrThrow(id);
        requireEditor(id);

        conferenceRoleRepo.deleteAll(conferenceRoleRepo.findByConferenceId(id));
        conferenceRepo.delete(conference);
    }

    Conference findConferenceOrThrow(UUID id) {
        return conferenceRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conference not found"));
    }

    void requireEditor(UUID conferenceId) {
        UUID currentUserId = currentUserService.getCurrentUserId();
        boolean isEditor = conferenceRoleRepo.existsByUserIdAndConferenceIdAndRole(
                currentUserId,
                conferenceId,
                RoleType.EDITOR
        );
        if (!isEditor) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only an EDITOR of this conference can perform this action");
        }
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date must be on or after start date");
        }
    }

    private void validateTransition(ConferenceStatus current, ConferenceStatus next) {
        boolean valid = switch (current) {
            case OPEN -> next == ConferenceStatus.UNDER_REVIEW;
            case UNDER_REVIEW -> next == ConferenceStatus.CLOSED;
            case CLOSED -> next == ConferenceStatus.FINISHED;
            case FINISHED -> false;
        };
        if (!valid) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid state transition from " + current + " to " + next
            );
        }
    }
}
