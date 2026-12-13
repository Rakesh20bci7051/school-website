package com.school.repository;

import com.school.model.GalleryAlbum;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GalleryAlbumRepository extends JpaRepository<GalleryAlbum, Long> {
    Page<GalleryAlbum> findByDeletedFalseOrderByCreatedAtDesc(Pageable pageable);
    List<GalleryAlbum> findByDeletedTrueOrderByDeletedAtDesc();
}
