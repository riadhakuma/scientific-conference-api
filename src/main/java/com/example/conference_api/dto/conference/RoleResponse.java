package com.example.conference_api.dto.conference;

import com.example.conference_api.enums.RoleType;

import java.time.LocalDateTime;
import java.util.UUID;

public record RoleResponse(
        UUID id,
        UUID userId,
        UUID conferenceId,
        RoleType role,
        LocalDateTime assignedAt
) {
}
