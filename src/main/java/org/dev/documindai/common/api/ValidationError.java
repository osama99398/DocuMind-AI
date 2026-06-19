package org.dev.documindai.common.api;

public record ValidationError(
        String field,
        String message,
        String rejectedValue
) {
}

