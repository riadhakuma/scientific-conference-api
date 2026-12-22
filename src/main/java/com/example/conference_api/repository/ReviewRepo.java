package com.example.conference_api.repository;

import com.example.conference_api.entity.Review;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;
import java.util.List;

public interface ReviewRepo extends CrudRepository<Review, UUID> {
    List<Review> findBySubmissionId(UUID submissionId);
    List<Review> findBySubmissionConferenceId(UUID conferenceId);
    boolean existsBySubmissionIdAndReviewerId(UUID submissionId, UUID reviewerId);
}
