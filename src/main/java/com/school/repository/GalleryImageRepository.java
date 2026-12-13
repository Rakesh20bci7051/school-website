package com.school.repository;

import com.school.model.GalleryImage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GalleryImageRepository extends JpaRepository<GalleryImage, Long> {
    Page<GalleryImage> findByAlbumIdAndDeletedFalseOrderByIdDesc(Long albumId, Pageable pageable);
    Optional<GalleryImage> findFirstByAlbumIdAndDeletedFalseOrderByIdAsc(Long albumId);
    List<GalleryImage> findByDeletedTrueOrderByDeletedAtDesc();
}
