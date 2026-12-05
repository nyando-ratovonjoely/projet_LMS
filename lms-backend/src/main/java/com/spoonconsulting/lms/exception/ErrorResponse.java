package com.spoonconsulting.lms.exception;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ErrorResponse(
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors,
        Instant timestamp,
        List<String> details      // liste d'erreurs (ex : import Excel), null sinon
) {
    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(status, error, message, null, Instant.now(), null);
    }
}