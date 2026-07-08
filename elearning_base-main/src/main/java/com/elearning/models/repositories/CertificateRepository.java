package com.elearning.models.repositories;

import com.elearning.models.entities.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    // Used by the public verification endpoint (FR-11) and the lookup algorithm (SRS §7).
    Optional<Certificate> findByCertificateCode(String certificateCode);

    // Used by the STUDENT listing endpoint (FR-14) — returns all certificates owned by a user.
    List<Certificate> findByUserId(Long userId);

    // Used by the INSTRUCTOR listing endpoint (FR-15) — returns all certificates for a course.
    List<Certificate> findByCourseId(Long courseId);

    // Used as a duplicate-issuance guard (FR-07, BR-02) before creating a new certificate.
    boolean existsByUserIdAndCourseId(Long userId, Long courseId);
}
