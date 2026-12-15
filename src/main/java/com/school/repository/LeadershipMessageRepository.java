package com.school.repository;

import com.school.model.LeadershipMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LeadershipMessageRepository extends JpaRepository<LeadershipMessage, Long> {
    List<LeadershipMessage> findByDeletedFalseOrderBySortOrderAscIdAsc();
    List<LeadershipMessage> findByDeletedTrueOrderByDeletedAtDesc();
}
