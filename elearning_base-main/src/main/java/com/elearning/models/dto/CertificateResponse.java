package com.elearning.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CertificateResponse {

    // Internal ID — exposed for revoke endpoint (PATCH /certificates/{id}/revoke).
    private Long id;

    // Public identifier, safe to embed in URLs and printed credentials (SRS §4.3).
    private String certificateCode;

    // Issuance timestamp. Immutable after creation (BR-10).
    private LocalDateTime issueDate;

    // Computed at creation as issueDate + 1 year. Immutable (BR-01, BR-10).
    private LocalDateTime expiryDate;

    // Current lifecycle state: ACTIVE | EXPIRED | REVOKED (SRS §4.2).
    private String status;

    // Null unless the certificate has been revoked (BR-06).
    private LocalDateTime revokedDate;

    // Foreign-key value for issue/list responses (SRS §6.2 issue response shape).
    private Long userId;

    // Foreign-key value for issue/list responses.
    private Long courseId;

    // Included in verify response for human-readable output (SRS §6.2 verify response shape).
    private String courseTitle;

    // Included in verify response — maps to User.fullName (SRS §6.2 verify response shape).
    private String studentName;
}
