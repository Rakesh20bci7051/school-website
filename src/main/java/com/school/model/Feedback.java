package com.school.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "feedback")
@Getter
@Setter
public class Feedback {
    public enum Type { COMPLAINT, SUGGESTION, REVIEW }
    public enum Status { NEW, READ, RESOLVED }
    public enum Review { NOT_APPLICABLE, PENDING, APPROVED, REJECTED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Type type;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 150)
    private String email;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String message;

    private Integer rating;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.NEW;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Review reviewStatus = Review.NOT_APPLICABLE;

    private LocalDateTime createdAt = LocalDateTime.now();
}
