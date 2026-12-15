package com.school.repository;

import com.school.model.SchoolTimelineEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SchoolTimelineRepository extends JpaRepository<SchoolTimelineEntry, Long> {
    List<SchoolTimelineEntry> findByDeletedFalseOrderByEntryDateAscIdAsc();
    List<SchoolTimelineEntry> findByDeletedTrueOrderByDeletedAtDesc();
}
