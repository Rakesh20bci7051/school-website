package com.school.repository;

import com.school.model.HomeHeroImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HomeHeroImageRepository extends JpaRepository<HomeHeroImage, Long> {
    List<HomeHeroImage> findByDeletedFalseOrderByIdAsc();
    List<HomeHeroImage> findByDeletedTrueOrderByDeletedAtDesc();
}
