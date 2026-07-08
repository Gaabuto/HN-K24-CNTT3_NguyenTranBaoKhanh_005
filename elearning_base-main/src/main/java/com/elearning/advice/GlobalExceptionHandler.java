package com.elearning.advice;

import com.elearning.exceptions.BusinessException;
import com.elearning.exceptions.CertificateExpiredException;
import com.elearning.exceptions.CertificateNotFoundException;
import com.elearning.exceptions.CertificateRevokedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // ─────────────────────────────────────────────────────────────────────────
    // Certificate-specific exceptions (SRS §10, Task 3)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Thrown by verifyCertificate() — Step 2 (SRS §7).
     * The certificate code does not exist in the database.
     */
    @ExceptionHandler(CertificateNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleCertificateNotFoundException(CertificateNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(HttpStatus.NOT_FOUND.value(), ex.getMessage()));
    }

    /**
     * Thrown by verifyCertificate() — Step 3 (SRS §7).
     * The certificate has been revoked and cannot be presented as valid.
     */
    @ExceptionHandler(CertificateRevokedException.class)
    public ResponseEntity<ApiResponse<Void>> handleCertificateRevokedException(CertificateRevokedException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(HttpStatus.BAD_REQUEST.value(), ex.getMessage()));
    }

    /**
     * Thrown by verifyCertificate() — Step 4 (SRS §7).
     * The certificate's expiryDate has passed.
     */
    @ExceptionHandler(CertificateExpiredException.class)
    public ResponseEntity<ApiResponse<Void>> handleCertificateExpiredException(CertificateExpiredException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(HttpStatus.BAD_REQUEST.value(), ex.getMessage()));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // General application exceptions
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Handles BusinessException thrown throughout the service layer.
     * The exception carries its own HTTP status code.
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException ex) {
        return ResponseEntity.status(ex.getCode())
                .body(ApiResponse.error(ex.getCode(), ex.getMessage()));
    }

    /**
     * Handles @Valid validation failures on request bodies.
     * Collects all field-level error messages and returns 400.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors()
                .stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(HttpStatus.BAD_REQUEST.value(), message));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Security exceptions
    // ─────────────────────────────────────────────────────────────────────────

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthenticationException(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(HttpStatus.UNAUTHORIZED.value(), "Unauthorized: " + ex.getMessage()));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Fallback
    // ─────────────────────────────────────────────────────────────────────────

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGlobalException(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Internal Server Error: " + ex.getMessage()));
    }
}
