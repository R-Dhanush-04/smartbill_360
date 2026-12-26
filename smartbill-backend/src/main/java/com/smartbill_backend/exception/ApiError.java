
package com.smartbill_backend.exception;

import java.util.Map;

public record ApiError(
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors,
        String timestamp
) {

    public ApiError {
        fieldErrors = fieldErrors != null
                ? Map.copyOf(fieldErrors)
                : Map.of();
    }
}
