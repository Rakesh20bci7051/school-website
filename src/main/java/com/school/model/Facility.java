package com.school.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "facilities")
@Getter
@Setter
public class Facility extends Archivable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String name;

    @Size(max = 2000)
    @Column(columnDefinition = "TEXT")
    private String description;

    private String photoPath;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "facility_photos", joinColumns = @JoinColumn(name = "facility_id"))
    @OrderColumn(name = "photo_order")
    @Column(name = "photo_path", nullable = false)
    private List<String> photoPaths = new ArrayList<>();

    private int sortOrder = 0;

    public List<String> getAllPhotoPaths() {
        List<String> photos = new ArrayList<>();
        if (photoPath != null && !photoPath.isBlank()) photos.add(photoPath);
        photos.addAll(photoPaths);
        return photos;
    }
}
