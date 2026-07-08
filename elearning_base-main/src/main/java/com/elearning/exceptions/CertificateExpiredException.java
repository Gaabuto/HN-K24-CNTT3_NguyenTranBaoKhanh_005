package com.elearning.exceptions;

/**
 * Thrown when a certificate has passed its expiryDate and is presented for verification.
 * Maps to HTTP 400 in GlobalExceptionHandler.
 * Used in the verify lookup flow (SRS §7, Step 4).
 */
public class CertificateExpiredException extends RuntimeException {

    public CertificateExpiredException(String message) {
        super(message);
    }
}
