package com.example.conference_api.dto.conference;

import com.example.conference_api.enums.RoleType;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RoleAssignmentRequest(
        @NotNull(message = "User ID is required")
        UUID userId,

        @NotNull(message = "Role is required")
        RoleType role
) {
}
