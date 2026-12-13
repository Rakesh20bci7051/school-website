package com.school.repository;

import com.school.model.Facility;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FacilityRepository extends JpaRepository<Facility, Long> {
    List<Facility> findByDeletedFalseOrderBySortOrderAscIdAsc();
    List<Facility> findByDeletedTrueOrderByDeletedAtDesc();
}
