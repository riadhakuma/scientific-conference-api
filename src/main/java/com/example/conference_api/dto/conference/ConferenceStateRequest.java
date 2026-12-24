package com.example.conference_api.dto.conference;

import com.example.conference_api.enums.ConferenceStatus;
import jakarta.validation.constraints.NotNull;

public record ConferenceStateRequest(
        @NotNull(message = "Status is required")
        ConferenceStatus status
) {
}
