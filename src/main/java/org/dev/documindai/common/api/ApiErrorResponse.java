package org.dev.documindai.common.api;

import java.time.OffsetDateTime;
import java.util.List;

public record ApiErrorResponse(
        boolean success,
        OffsetDateTime timestamp,
        String traceId,
        String code,
        String message,
        String path,
        List<ValidationError> validationErrors
) {

    public static ApiErrorResponse of(
            String traceId,
            String code,
            String message,
            String path,
            List<ValidationError> validationErrors
    ) {
        return new ApiErrorResponse(false, OffsetDateTime.now(), traceId, code, message, path, validationErrors);
    }
}

