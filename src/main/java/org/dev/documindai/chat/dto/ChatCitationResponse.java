package org.dev.documindai.chat.dto;

import org.dev.documindai.document.DocumentCategory;

import java.util.UUID;

public record ChatCitationResponse(
        int citationRank,
        Long chunkId,
        UUID documentId,
        String documentTitle,
        DocumentCategory category,
        int chunkIndex,
        double similarityScore,
        String excerpt
) {
}

