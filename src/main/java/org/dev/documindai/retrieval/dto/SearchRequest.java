package org.dev.documindai.retrieval.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.dev.documindai.document.DocumentCategory;

public record SearchRequest(
        @NotBlank(message = "query is required")
        @Size(min = 3, max = 500, message = "query must be between 3 and 500 characters")
        String query,

        @Min(value = 1, message = "topK must be at least 1")
        @Max(value = 20, message = "topK must be at most 20")
        Integer topK,

        DocumentCategory category
) {
}

