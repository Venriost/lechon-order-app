package com.lechon.common;

import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(ApiException.class)
    ResponseEntity<Map<String, String>> api(ApiException e) {
        return ResponseEntity.status(e.status()).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException e) {
        var f = e.getBindingResult().getFieldError();
        return ResponseEntity.badRequest().body(Map.of("error", f == null ? "Invalid request" : f.getField() + " " + f.getDefaultMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Map<String, String>> integrity(DataIntegrityViolationException e) {
        String m = String.valueOf(e.getMostSpecificCause().getMessage());
        if (m.contains("2 days notice")) return ResponseEntity.unprocessableEntity().body(Map.of("error", "Delivery requires at least 2 days notice"));
        if (m.contains("delivery_time_window")) return ResponseEntity.unprocessableEntity().body(Map.of("error", "Delivery time must be between 5:00 AM and 9:00 PM"));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Operation conflicts with existing data. Deactivate instead of deleting records that are in use."));
    }
}
