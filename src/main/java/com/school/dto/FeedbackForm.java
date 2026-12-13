package com.school.dto;

import com.school.model.Feedback;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class FeedbackForm {
    @NotNull(message = "Please choose a type")
    private Feedback.Type type;

    @NotBlank(message = "Please enter your name")
    @Size(max = 100)
    private String name;

    @Email(message = "Enter a valid email address")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Please write your message")
    @Size(max = 2000, message = "Message is too long (max 2000 characters)")
    private String message;

    @Min(1)
    @Max(5)
    private Integer rating;

    /** Honeypot: hidden field that real visitors never fill. */
    private String website;
}
