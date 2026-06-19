package org.dev.documindai.document.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.dev.documindai.document.DocumentCategory;

public record DocumentUploadRequest(
        @NotBlank(message = "title is required")
        @Size(max = 255, message = "title must be at most 255 characters")
        String title,

        @NotNull(message = "category is required")
        DocumentCategory category
) {
}

