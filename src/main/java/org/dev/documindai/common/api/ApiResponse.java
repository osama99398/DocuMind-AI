package org.dev.documindai.common.api;

import java.time.OffsetDateTime;

public record ApiResponse<T>(
        boolean success,
        OffsetDateTime timestamp,
        String traceId,
        T data
) {

    public static <T> ApiResponse<T> success(T data, String traceId) {
        return new ApiResponse<>(true, OffsetDateTime.now(), traceId, data);
    }
}

