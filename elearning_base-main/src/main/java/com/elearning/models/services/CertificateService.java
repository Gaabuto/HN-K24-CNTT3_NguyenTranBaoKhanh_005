package com.elearning.models.services;

import com.elearning.exceptions.BusinessException;
import com.elearning.exceptions.CertificateExpiredException;
import com.elearning.exceptions.CertificateNotFoundException;
import com.elearning.exceptions.CertificateRevokedException;
import com.elearning.models.dto.CertificateResponse;
import com.elearning.models.dto.IssueCertificateRequest;
import com.elearning.models.entities.Certificate;
import com.elearning.models.entities.Course;
import com.elearning.models.entities.User;
import com.elearning.models.repositories.CertificateRepository;
import com.elearning.models.repositories.CourseRepository;
import com.elearning.models.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CertificateService {

    private final CertificateRepository certificateRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;

    // ─────────────────────────────────────────────────────────────────────────
    // 1. ISSUE CERTIFICATE
    // SRS §3.1, FR-01 to FR-07, BR-01 to BR-03, BR-07 to BR-09, §10 error cases
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional
    public CertificateResponse issueCertificate(IssueCertificateRequest request) {

        // Resolve the authenticated instructor from the SecurityContext (SRS §8.3).
        User instructor = getAuthenticatedUser();

        // BR-09: the target course must exist.
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new BusinessException(404, "Course not found"));

        // BR-03 / SRS §8.2: the authenticated user must be the course instructor.
        if (!course.getInstructor().getId().equals(instructor.getId())) {
            throw new BusinessException(403, "You are not the instructor of this course");
        }

        // BR-08: the target user must exist.
        User student = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new BusinessException(404, "User not found"));

        // BR-08: the target user must have the STUDENT role.
        if (!"STUDENT".equals(student.getRole())) {
            throw new BusinessException(400, "Certificate can only be issued to a student");
        }

        // BR-02 / FR-07: a student may hold at most one certificate per course.
        if (certificateRepository.existsByUserIdAndCourseId(student.getId(), course.getId())) {
            throw new BusinessException(400, "Certificate already issued for this student and course");
        }

        // FR-04: issueDate is the current moment.
        LocalDateTime issueDate = LocalDateTime.now();

        // BR-01 / FR-05: expiryDate is exactly issueDate + 1 year (365 days).
        LocalDateTime expiryDate = issueDate.plusYears(1);

        // BR-07 / FR-03: generate a unique, human-readable certificateCode.
        String certificateCode = generateUniqueCertificateCode();

        // FR-06: initial status is ACTIVE.
        // BR-06: revokedDate is null — certificate has never been revoked.
        Certificate certificate = new Certificate();
        certificate.setCertificateCode(certificateCode);
        certificate.setIssueDate(issueDate);
        certificate.setExpiryDate(expiryDate);
        certificate.setStatus("ACTIVE");
        certificate.setRevokedDate(null);
        certificate.setUser(student);
        certificate.setCourse(course);

        Certificate saved = certificateRepository.save(certificate);
        return toFullResponse(saved);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 2. REVOKE CERTIFICATE
    // SRS §3.2, FR-08 to FR-10, BR-04 to BR-06, §10 error cases
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional
    public CertificateResponse revokeCertificate(Long certificateId) {

        // Resolve the authenticated instructor from the SecurityContext (SRS §8.3).
        User instructor = getAuthenticatedUser();

        // Find the certificate — throw 404 if it does not exist (SRS §10).
        Certificate certificate = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new BusinessException(404, "Certificate not found"));

        // BR-04 / SRS §8.2: the authenticated user must own the course this certificate belongs to.
        if (!certificate.getCourse().getInstructor().getId().equals(instructor.getId())) {
            throw new BusinessException(403, "You are not the instructor of this course");
        }

        // BR-05: a REVOKED certificate cannot be revoked again.
        if ("REVOKED".equals(certificate.getStatus())) {
            throw new BusinessException(400, "Certificate is already revoked");
        }

        // BR-05: an EXPIRED certificate cannot be revoked.
        if ("EXPIRED".equals(certificate.getStatus())) {
            throw new BusinessException(400, "Certificate is already expired");
        }

        // FR-09: set status to REVOKED and record the revocation timestamp.
        certificate.setStatus("REVOKED");
        certificate.setRevokedDate(LocalDateTime.now());

        Certificate saved = certificateRepository.save(certificate);
        return toRevokeResponse(saved);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. VERIFY CERTIFICATE (public lookup — no auth required)
    // SRS §7 lookup algorithm — exact validation order is mandatory.
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional
    public CertificateResponse verifyCertificate(String certificateCode) {

        // Step 1 + Step 2: find by code. Throw CertificateNotFoundException if not found (SRS §7).
        Certificate certificate = certificateRepository.findByCertificateCode(certificateCode)
                .orElseThrow(() -> new CertificateNotFoundException("Certificate not found"));

        // Step 3: REVOKED check must come before expiry check (exact SRS §7 validation order).
        if ("REVOKED".equals(certificate.getStatus())) {
            throw new CertificateRevokedException("Certificate is already revoked");
        }

        // Step 4: lazy expiry — if ACTIVE and past expiryDate, persist the EXPIRED status (A-03).
        if ("ACTIVE".equals(certificate.getStatus()) && LocalDateTime.now().isAfter(certificate.getExpiryDate())) {
            certificate.setStatus("EXPIRED");
            certificateRepository.save(certificate);
        }

        // Step 4 continued: throw CertificateExpiredException if status is now EXPIRED.
        if ("EXPIRED".equals(certificate.getStatus())) {
            throw new CertificateExpiredException("Certificate is already expired");
        }

        // Step 5: return human-readable response (SRS §6.2 verify response shape).
        return toVerifyResponse(certificate);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 4. GET MY CERTIFICATES (STUDENT)
    // FR-14, FR-16 — returns only the authenticated student's own certificates.
    // ─────────────────────────────────────────────────────────────────────────

    public List<CertificateResponse> getMyCertificates() {
        User student = getAuthenticatedUser();
        return certificateRepository.findByUserId(student.getId())
                .stream()
                .map(this::toFullResponse)
                .collect(Collectors.toList());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 5. GET CERTIFICATES BY COURSE (INSTRUCTOR)
    // FR-15, SRS §8.1 — instructor must own the course.
    // ─────────────────────────────────────────────────────────────────────────

    public List<CertificateResponse> getCertificatesByCourse(Long courseId) {
        User instructor = getAuthenticatedUser();

        // BR-03 / SRS §8.2: course must exist and belong to the caller.
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new BusinessException(404, "Course not found"));

        if (!course.getInstructor().getId().equals(instructor.getId())) {
            throw new BusinessException(403, "You are not the instructor of this course");
        }

        return certificateRepository.findByCourseId(courseId)
                .stream()
                .map(this::toFullResponse)
                .collect(Collectors.toList());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PRIVATE HELPERS
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Resolves the currently authenticated user from Spring Security's context.
     * Uses email (username) to load the full User entity from the database.
     * This matches the approach described in SRS §8.3.
     */
    private User getAuthenticatedUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(401, "Authenticated user not found"));
    }

    /**
     * Generates a unique certificate code in the format: CERT-{YEAR}-{8 ALPHANUMERIC CHARS}.
     * Example: CERT-2026-A1B2C3D4
     * Retries until a code is found that does not already exist in the database (BR-07, A-02).
     */
    private String generateUniqueCertificateCode() {
        String code;
        int year = LocalDateTime.now().getYear();
        do {
            String suffix = UUID.randomUUID().toString()
                    .replace("-", "")
                    .substring(0, 8)
                    .toUpperCase();
            code = "CERT-" + year + "-" + suffix;
        } while (certificateRepository.findByCertificateCode(code).isPresent());
        return code;
    }

    /**
     * Maps a Certificate to the full response shape used by issue and list endpoints.
     * Includes userId and courseId as foreign-key values (SRS §6.2 issue response).
     */
    private CertificateResponse toFullResponse(Certificate cert) {
        return CertificateResponse.builder()
                .id(cert.getId())
                .certificateCode(cert.getCertificateCode())
                .issueDate(cert.getIssueDate())
                .expiryDate(cert.getExpiryDate())
                .status(cert.getStatus())
                .revokedDate(cert.getRevokedDate())
                .userId(cert.getUser().getId())
                .courseId(cert.getCourse().getId())
                .build();
    }

    /**
     * Maps a Certificate to the partial response shape used by the revoke endpoint.
     * Includes only the fields relevant to a revocation confirmation (SRS §6.2 revoke response).
     */
    private CertificateResponse toRevokeResponse(Certificate cert) {
        return CertificateResponse.builder()
                .id(cert.getId())
                .certificateCode(cert.getCertificateCode())
                .status(cert.getStatus())
                .revokedDate(cert.getRevokedDate())
                .build();
    }

    /**
     * Maps a Certificate to the verify response shape.
     * Includes human-readable courseTitle and studentName instead of raw IDs (SRS §6.2 verify response).
     */
    private CertificateResponse toVerifyResponse(Certificate cert) {
        return CertificateResponse.builder()
                .certificateCode(cert.getCertificateCode())
                .issueDate(cert.getIssueDate())
                .expiryDate(cert.getExpiryDate())
                .status(cert.getStatus())
                .courseTitle(cert.getCourse().getTitle())
                .studentName(cert.getUser().getFullName())
                .build();
    }
}
