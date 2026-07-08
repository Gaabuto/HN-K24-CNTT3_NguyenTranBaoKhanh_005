package com.elearning.exceptions;

/**
 * Thrown when a certificate has been revoked and is presented for verification.
 * Maps to HTTP 400 in GlobalExceptionHandler.
 * Used in the verify lookup flow (SRS §7, Step 3).
 */
public class CertificateRevokedException extends RuntimeException {

    public CertificateRevokedException(String message) {
        super(message);
    }
}
