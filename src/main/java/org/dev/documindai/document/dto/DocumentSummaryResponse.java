package org.dev.documindai.document.dto;

import org.dev.documindai.document.DocumentCategory;
import org.dev.documindai.document.DocumentStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentSummaryResponse(
        UUID id,
        String title,
        String filename,
        DocumentCategory category,
        DocumentStatus status,
        String uploadedBy,
        long fileSizeBytes,
        int chunkCount,
        String indexedEmbeddingModel,
        Integer indexedEmbeddingDimensions,
        boolean reindexRequired,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}

