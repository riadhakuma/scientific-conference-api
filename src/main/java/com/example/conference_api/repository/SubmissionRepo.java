package com.example.conference_api.repository;

import com.example.conference_api.models.Submission;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.UUID;

public interface SubmissionRepo extends CrudRepository<Submission, UUID> {
    List<Submission> findByConferenceId(UUID conferenceId);
    List<Submission> findByAuthorsId(UUID authorId);
    List<Submission> findByReviewersId(UUID reviewerId);
}
