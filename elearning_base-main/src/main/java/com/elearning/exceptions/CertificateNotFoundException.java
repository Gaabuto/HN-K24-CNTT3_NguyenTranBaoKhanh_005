package com.elearning.exceptions;

/**
 * Thrown when a certificate lookup by certificateCode returns no result.
 * Maps to HTTP 404 in GlobalExceptionHandler.
 * Used in the verify lookup flow (SRS §7, Step 2).
 */
public class CertificateNotFoundException extends RuntimeException {

    public CertificateNotFoundException(String message) {
        super(message);
    }
}
