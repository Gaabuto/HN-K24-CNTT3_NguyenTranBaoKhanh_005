package com.elearning.models.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class IssueCertificateRequest {

    // The ID of the STUDENT who will receive the certificate (BR-08).
    @NotNull(message = "userId is required")
    private Long userId;

    // The ID of the Course this certificate is being issued for (BR-09).
    @NotNull(message = "courseId is required")
    private Long courseId;
}
