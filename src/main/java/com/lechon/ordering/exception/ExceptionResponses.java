package com.lechon.ordering.exception;

import java.util.Map;
public record ExceptionResponses(int status, String message, long timeStamp,
                                 Map<String, String> fieldErrors) {
    public static ExceptionResponses of(int status, String message) {
        return new ExceptionResponses(status, message, System.currentTimeMillis(), Map.of());
    }
}
