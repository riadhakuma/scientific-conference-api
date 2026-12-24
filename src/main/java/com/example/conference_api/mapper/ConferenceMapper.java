package com.example.conference_api.mapper;

import com.example.conference_api.dto.conference.ConferenceRequest;
import com.example.conference_api.dto.conference.ConferenceResponse;
import com.example.conference_api.dto.conference.RoleResponse;
import com.example.conference_api.enums.ConferenceStatus;
import com.example.conference_api.models.Conference;
import com.example.conference_api.models.ConferenceRole;
import com.example.conference_api.models.User;
import org.springframework.stereotype.Component;

@Component
public class ConferenceMapper {

    public Conference toEntity(ConferenceRequest request, User creator) {
        return Conference.builder()
                .title(request.title().trim())
                .theme(request.theme().trim())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .status(ConferenceStatus.OPEN)
                .creator(creator)
                .build();
    }

    public ConferenceResponse toResponse(Conference conference) {
        return new ConferenceResponse(
                conference.getId(),
                conference.getTitle(),
                conference.getTheme(),
                conference.getStartDate(),
                conference.getEndDate(),
                conference.getStatus(),
                conference.getCreator().getId(),
                conference.getCreatedAt()
        );
    }

    public RoleResponse toRoleResponse(ConferenceRole conferenceRole) {
        return new RoleResponse(
                conferenceRole.getId(),
                conferenceRole.getUser().getId(),
                conferenceRole.getConference().getId(),
                conferenceRole.getRole(),
                conferenceRole.getAssignedAt()
        );
    }
}
