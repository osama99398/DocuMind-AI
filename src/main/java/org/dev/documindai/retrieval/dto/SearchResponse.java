package org.dev.documindai.retrieval.dto;

import java.util.List;

public record SearchResponse(
        String query,
        int topK,
        int totalMatches,
        List<SearchResultChunkResponse> matches
) {
}

