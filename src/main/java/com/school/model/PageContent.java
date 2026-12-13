package com.school.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Editable text blocks (home banner, about, contact ...) identified by a key. */
@Entity
@Table(name = "page_content")
@Getter
@Setter
public class PageContent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String contentKey;

    @Column(nullable = false, length = 100)
    private String label;

    @Column(columnDefinition = "TEXT")
    private String contentValue;
}
