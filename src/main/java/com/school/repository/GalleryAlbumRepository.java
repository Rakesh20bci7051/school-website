package com.school.repository;

import com.school.model.GalleryAlbum;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GalleryAlbumRepository extends JpaRepository<GalleryAlbum, Long> {
    Page<GalleryAlbum> findByDeletedFalseOrderByCreatedAtDesc(Pageable pageable);
    @Query("""
            select album from GalleryAlbum album
            where album.deleted = false
              and (album.category = :category or (:category = 'Campus' and album.category is null))
            order by album.createdAt desc
            """)
    Page<GalleryAlbum> findActiveByCategory(@Param("category") String category, Pageable pageable);
    List<GalleryAlbum> findByDeletedTrueOrderByDeletedAtDesc();
}
