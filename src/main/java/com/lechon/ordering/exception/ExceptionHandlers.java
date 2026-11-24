package com.lechon.ordering.exception;

import java.util.LinkedHashMap;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ExceptionHandlers {
    private static final Logger log = LoggerFactory.getLogger(ExceptionHandlers.class);

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ExceptionResponses> status(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(ExceptionResponses.of(
                ex.getStatusCode().value(), ex.getReason()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ExceptionResponses> validation(MethodArgumentNotValidException ex) {
        var fields = new LinkedHashMap<String, String>();
        ex.getBindingResult().getFieldErrors().forEach(e -> fields.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ExceptionResponses(400, "Check the request fields",
                System.currentTimeMillis(), fields));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            HandlerMethodValidationException.class, ConstraintViolationException.class})
    public ResponseEntity<ExceptionResponses> badRequest(Exception ex) {
        return reply(HttpStatus.BAD_REQUEST, "Invalid request body or parameter");
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ExceptionResponses> authentication(AuthenticationException ex) {
        return reply(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ExceptionResponses> denied(AccessDeniedException ex) {
        return reply(HttpStatus.FORBIDDEN, "You do not have permission for this action");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ExceptionResponses> conflict(DataIntegrityViolationException ex) {
        return reply(HttpStatus.CONFLICT, "The record conflicts with existing data");
    }

    /** Last resort: Spring web exceptions keep their own status; anything else is a generic 500 with no details. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ExceptionResponses> fallback(Exception ex) {
        if (ex instanceof ErrorResponse er) {
            int code = er.getStatusCode().value();
            return ResponseEntity.status(code).body(ExceptionResponses.of(code,
                    code < 500 ? "The request could not be processed" : "Unexpected server error"));
        }
        log.error("Unhandled exception", ex);
        return reply(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error");
    }

    private ResponseEntity<ExceptionResponses> reply(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(ExceptionResponses.of(status.value(), message));
    }
}
