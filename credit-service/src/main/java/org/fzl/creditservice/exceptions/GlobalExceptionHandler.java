package org.fzl.creditservice.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private Map<String, Object> createResponse(
            HttpStatus status,
            String message) {

        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", Instant.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);

        return body;
    }

    @ExceptionHandler(CreditRequestNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(
            CreditRequestNotFoundException ex) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(createResponse(HttpStatus.NOT_FOUND, ex.getMessage()));
    }

    @ExceptionHandler(InvalidCreditRequestException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidRequest(
            InvalidCreditRequestException ex) {

        return ResponseEntity.badRequest()
                .body(createResponse(HttpStatus.BAD_REQUEST, ex.getMessage()));
    }

    @ExceptionHandler(CreditRequestConflictException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(
            CreditRequestConflictException ex) {

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(createResponse(HttpStatus.CONFLICT, ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage())
        );

        Map<String, Object> body = createResponse(
                HttpStatus.BAD_REQUEST,
                "Validation failed"
        );

        body.put("details", errors);

        return ResponseEntity.badRequest().body(body);
    }
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> handleInternalServiceError(
            IllegalStateException ex) {

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(createResponse(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        ex.getMessage()
                ));
    }
}
