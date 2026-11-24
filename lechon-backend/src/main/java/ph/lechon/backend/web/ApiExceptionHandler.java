package ph.lechon.backend.web;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.bind.MethodArgumentNotValidException;

import ph.lechon.backend.common.AuthFailedException;
import ph.lechon.backend.common.BadRequestException;
import ph.lechon.backend.db.DbException;
import ph.lechon.backend.db.DbMessages;

/**
 * Turns database rule violations into clean API answers.
 * Our own lifecycle/validation messages (SQL state P0001) are safe to show.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(DbException.class)
    ResponseEntity<Map<String, String>> handle(DbException e) {
        String state = e.getSqlState() == null ? "" : e.getSqlState();
        log.warn("Database error (SQL state {}): {}", state, DbMessages.clean(e.getMessage()));
        return switch (state) {
            case "P0001" -> body(HttpStatus.CONFLICT, DbMessages.clean(e.getMessage()));                  // lifecycle / schedule rules
            case "42501" -> body(HttpStatus.FORBIDDEN, "You are not allowed to do that");          // RLS / privileges
            case "23505" -> body(HttpStatus.CONFLICT, "That record already exists");               // unique
            case "23514" -> body(HttpStatus.UNPROCESSABLE_ENTITY, "A value is not allowed");       // check
            case "23503" -> body(HttpStatus.UNPROCESSABLE_ENTITY, "A referenced record does not exist"); // foreign key
            default -> body(HttpStatus.INTERNAL_SERVER_ERROR, "Database error");
        };
    }

    @ExceptionHandler(BadRequestException.class)
    ResponseEntity<Map<String, String>> handle(BadRequestException e) {
        return body(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(AuthFailedException.class)
    ResponseEntity<Map<String, String>> handle(AuthFailedException e) {
        return body(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    /** Bean Validation failures on request bodies, e.g. "delivery.city: must not be blank" */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> handle(MethodArgumentNotValidException e) {
        var err = e.getBindingResult().getFieldErrors().stream().findFirst();
        String msg = err.map(f -> f.getField() + ": " + f.getDefaultMessage()).orElse("Invalid request");
        return body(HttpStatus.BAD_REQUEST, msg);
    }

    private static ResponseEntity<Map<String, String>> body(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}