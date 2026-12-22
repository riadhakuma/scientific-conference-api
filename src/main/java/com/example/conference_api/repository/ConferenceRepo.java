package com.example.conference_api.repository;

import com.example.conference_api.entity.Conference;
import com.example.conference_api.entity.ConferenceRole;
import com.example.conference_api.enums.ConferenceStatus;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.UUID;

public interface ConferenceRepo extends CrudRepository<Conference, UUID> {
    List<Conference>findByStatus(ConferenceStatus status);
    List<Conference> findByTheme(String theme);
    List<ConferenceRole> findByConferenceId(UUID conferenceId);
}
