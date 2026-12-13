package com.school.repository;

import com.school.model.Feedback;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    Page<Feedback> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<Feedback> findByTypeOrderByCreatedAtDesc(Feedback.Type type, Pageable pageable);
    List<Feedback> findTop10ByTypeAndReviewStatusOrderByCreatedAtDesc(Feedback.Type type, Feedback.Review review);
    long countByStatus(Feedback.Status status);
    long countByReviewStatus(Feedback.Review review);
}
