package com.school.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "gallery_albums")
@Getter
@Setter
public class GalleryAlbum extends Archivable {
    public static final List<String> CATEGORIES =
            List.of("Campus", "Classrooms", "Sports", "Cultural", "Achievements");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String title;

    @Size(max = 500)
    @Column(length = 500)
    private String description;

    @Pattern(regexp = "Campus|Classrooms|Sports|Cultural|Achievements")
    @Size(max = 32)
    @Column(length = 32)
    private String category = "Campus";

    private String coverPath;

    private LocalDateTime createdAt = LocalDateTime.now();

    @PostLoad
    private void defaultMissingCategory() {
        if (category == null || category.isBlank()) category = "Campus";
    }

    @PrePersist
    @PreUpdate
    private void normalizeCategory() {
        if (category == null || category.isBlank()) category = "Campus";
    }
}
