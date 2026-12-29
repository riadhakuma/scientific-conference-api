package com.example.conference_api.dto.conference;

import com.example.conference_api.enums.ConferenceStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record ConferenceResponse(
        UUID id,
        String title,
        String theme,
        LocalDate startDate,
        LocalDate endDate,
        ConferenceStatus status,
        UUID creatorId,
        LocalDateTime createdAt
) {
}
