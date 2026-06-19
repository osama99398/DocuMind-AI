package org.dev.documindai.chat.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.dev.documindai.document.DocumentCategory;

import java.util.UUID;

public record ChatAskRequest(
        @NotBlank(message = "question is required")
        @Size(min = 3, max = 1000, message = "question must be between 3 and 1000 characters")
        String question,

        @Min(value = 1, message = "topK must be at least 1")
        @Max(value = 20, message = "topK must be at most 20")
        Integer topK,

        DocumentCategory category,
        UUID sessionId
) {
}

