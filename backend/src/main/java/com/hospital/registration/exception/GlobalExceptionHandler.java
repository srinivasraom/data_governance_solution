package com.hospital.registration.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> handleAuthenticationException(AuthenticationException ex) {
        logger.warn("Authentication failed: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_ERROR", ex.getMessage());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFoundException(ResourceNotFoundException ex) {
        logger.info("Resource not found: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(ValidationException ex) {
        logger.info("Validation failed: {}", ex.getMessage());
        Map<String, Object> response = buildErrorResponseBody(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", ex.getMessage());
        if (!ex.getErrors().isEmpty()) {
            List<Map<String, String>> details = ex.getErrors().entrySet().stream()
                    .map(e -> Map.of("field", e.getKey(), "message", e.getValue()))
                    .toList();
            ((Map<String, Object>) response.get("error")).put("details", details);
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        logger.info("Validation failed for request");
        Map<String, Object> response = buildErrorResponseBody(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Validation failed");
        List<Map<String, String>> details = ex.getBindingResult().getFieldErrors().stream()
                .map(this::mapFieldError)
                .toList();
        ((Map<String, Object>) response.get("error")).put("details", details);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(PolicyViolationException.class)
    public ResponseEntity<Map<String, Object>> handlePolicyViolationException(PolicyViolationException ex) {
        logger.warn("Policy violation: {} - {}", ex.getPolicyName(), ex.getReason());
        return buildErrorResponse(HttpStatus.FORBIDDEN, "AUTHORIZATION_ERROR", ex.getMessage());
    }

    @ExceptionHandler(ObligationNotSatisfiedException.class)
    public ResponseEntity<Map<String, Object>> handleObligationNotSatisfiedException(ObligationNotSatisfiedException ex) {
        logger.warn("Obligation not satisfied: {}", ex.getUnsatisfiedObligations());
        Map<String, Object> response = buildErrorResponseBody(HttpStatus.FORBIDDEN, "OBLIGATION_ERROR", ex.getMessage());
        Map<String, Object> errorBody = (Map<String, Object>) response.get("error");
        errorBody.put("obligations", ex.getUnsatisfiedObligations());
        errorBody.put("requiredActions", ex.getRequiredActions());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        logger.error("Unexpected error occurred", ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "An unexpected error occurred. Please try again later.");
    }

    private ResponseEntity<Map<String, Object>> buildErrorResponse(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(buildErrorResponseBody(status, code, message));
    }

    private Map<String, Object> buildErrorResponseBody(HttpStatus status, String code, String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("code", code);
        error.put("message", message);
        error.put("timestamp", LocalDateTime.now().toString());
        error.put("traceId", UUID.randomUUID().toString());

        Map<String, Object> response = new HashMap<>();
        response.put("error", error);
        return response;
    }

    private Map<String, String> mapFieldError(FieldError fieldError) {
        return Map.of(
                "field", fieldError.getField(),
                "message", fieldError.getDefaultMessage() != null ? fieldError.getDefaultMessage() : "Invalid value"
        );
    }
}
