package com.school.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "gallery_images")
@Getter
@Setter
public class GalleryImage extends Archivable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "album_id")
    private GalleryAlbum album;

    @Column(nullable = false)
    private String filePath;

    @Column(length = 200)
    private String caption;

    private LocalDateTime uploadedAt = LocalDateTime.now();
}
