package com.elearning.controllers;

import com.elearning.advice.ApiResponse;
import com.elearning.models.dto.CertificateResponse;
import com.elearning.models.dto.IssueCertificateRequest;
import com.elearning.models.services.CertificateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/certificates")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateService certificateService;

    // ─────────────────────────────────────────────────────────────────────────
    // POST /api/v1/certificates
    // Issue a new certificate. Requires INSTRUCTOR role (enforced in service).
    // SRS §6.1, FR-01 to FR-07
    // ─────────────────────────────────────────────────────────────────────────
    @PostMapping
    public ResponseEntity<ApiResponse<CertificateResponse>> issueCertificate(
            @Valid @RequestBody IssueCertificateRequest request) {
        CertificateResponse data = certificateService.issueCertificate(request);
        return ResponseEntity.ok(ApiResponse.success(data, "Certificate issued successfully"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PATCH /api/v1/certificates/{id}/revoke
    // Revoke an existing certificate. Requires INSTRUCTOR role (enforced in service).
    // SRS §6.1, FR-08 to FR-10
    // ─────────────────────────────────────────────────────────────────────────
    @PatchMapping("/{id}/revoke")
    public ResponseEntity<ApiResponse<CertificateResponse>> revokeCertificate(
            @PathVariable Long id) {
        CertificateResponse data = certificateService.revokeCertificate(id);
        return ResponseEntity.ok(ApiResponse.success(data, "Certificate revoked successfully"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GET /api/v1/certificates/verify/{certificateCode}
    // Public certificate lookup — no authentication required.
    // SRS §6.1, §7, FR-11 to FR-13
    // ─────────────────────────────────────────────────────────────────────────
    @GetMapping("/verify/{certificateCode}")
    public ResponseEntity<ApiResponse<CertificateResponse>> verifyCertificate(
            @PathVariable String certificateCode) {
        CertificateResponse data = certificateService.verifyCertificate(certificateCode);
        return ResponseEntity.ok(ApiResponse.success(data, "Certificate found"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GET /api/v1/certificates/my
    // Returns all certificates of the authenticated student.
    // SRS §6.1, FR-14, FR-16
    // ─────────────────────────────────────────────────────────────────────────
    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<CertificateResponse>>> getMyCertificates() {
        List<CertificateResponse> data = certificateService.getMyCertificates();
        return ResponseEntity.ok(ApiResponse.success(data, "Fetched certificates successfully"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GET /api/v1/certificates/course/{courseId}
    // Returns all certificates for a course owned by the authenticated instructor.
    // SRS §6.1, FR-15
    // ─────────────────────────────────────────────────────────────────────────
    @GetMapping("/course/{courseId}")
    public ResponseEntity<ApiResponse<List<CertificateResponse>>> getCertificatesByCourse(
            @PathVariable Long courseId) {
        List<CertificateResponse> data = certificateService.getCertificatesByCourse(courseId);
        return ResponseEntity.ok(ApiResponse.success(data, "Fetched certificates for course successfully"));
    }
}
