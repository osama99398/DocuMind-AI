package org.dev.documindai.document.dto;

public record DocumentChunkResponse(
        Long id,
        int chunkIndex,
        int characterCount,
        String content,
        String embeddingModel,
        Double similarityScore
) {
}

