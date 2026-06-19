package org.dev.documindai.document.dto;

import org.dev.documindai.document.DocumentCategory;
import org.dev.documindai.document.DocumentStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record DocumentResponse(
        UUID id,
        String title,
        String filename,
        String contentType,
        DocumentCategory category,
        DocumentStatus status,
        String uploadedBy,
        long fileSizeBytes,
        int extractedTextLength,
        int chunkCount,
        String indexedEmbeddingModel,
        Integer indexedEmbeddingDimensions,
        boolean reindexRequired,
        String checksumSha256,
        String failureReason,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<DocumentChunkResponse> chunks
) {
}

