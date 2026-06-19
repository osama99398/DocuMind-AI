package org.dev.documindai.retrieval.dto;

import org.dev.documindai.document.DocumentCategory;

import java.util.UUID;

public record SearchResultChunkResponse(
        Long chunkId,
        UUID documentId,
        String documentTitle,
        DocumentCategory category,
        int chunkIndex,
        String content,
        int characterCount,
        double similarityScore
) {
}

