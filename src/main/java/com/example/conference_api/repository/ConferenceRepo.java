package com.example.conference_api.repository;

import com.example.conference_api.models.Conference;
import com.example.conference_api.enums.ConferenceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConferenceRepo extends JpaRepository<Conference, UUID> {
    List<Conference> findByStatus(ConferenceStatus status);
    List<Conference> findByTheme(String theme);
    List<Conference> findByCreatorId(UUID creatorId);
    List<Conference> findByStatusAndTheme(ConferenceStatus status, String theme);
}
