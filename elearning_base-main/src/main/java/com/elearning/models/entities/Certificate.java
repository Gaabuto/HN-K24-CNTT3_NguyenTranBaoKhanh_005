package com.elearning.models.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "certificates",
        uniqueConstraints = {
                // BR-07: certificateCode is globally unique
                @UniqueConstraint(name = "uk_certificate_code", columnNames = "certificate_code"),
                // BR-02 / SRS §5.3: one certificate per student per course
                @UniqueConstraint(name = "uk_user_course", columnNames = {"user_id", "course_id"})
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Human-readable public identifier — safe to expose in URLs and printed credentials.
    // UNIQUE enforced at both DB level (above) and column level for Hibernate schema generation.
    @Column(name = "certificate_code", nullable = false, unique = true)
    private String certificateCode;

    // Anchor for all date calculations. Set to NOW() at issuance. Immutable after creation (BR-10).
    @Column(name = "issue_date", nullable = false)
    private LocalDateTime issueDate;

    // Stored explicitly as issueDate + 365 days (BR-01).
    // Explicit storage enables indexed range queries and batch expiry jobs.
    // Immutable after creation (BR-10).
    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;

    // Lifecycle state: ACTIVE | EXPIRED | REVOKED (SRS §4.2).
    // Stored as a plain String to match the existing User.role convention in this project.
    @Column(nullable = false)
    private String status;

    // Nullable — only populated when status transitions to REVOKED (FR-09, BR-06).
    // NULL means the certificate has never been revoked.
    @Column(name = "revoked_date")
    private LocalDateTime revokedDate;

    // The STUDENT who holds this certificate. Never null — a certificate must have an owner.
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // The Course this certificate was issued for. Never null — provides full traceability.
    @ManyToOne
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;
}
