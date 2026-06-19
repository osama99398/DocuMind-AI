package org.dev.documindai.ingestion;

import org.dev.documindai.common.exception.BadRequestException;
import org.dev.documindai.config.DocuMindProperties;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class DocumentChunkingService {

    private final DocuMindProperties properties;

    public DocumentChunkingService(DocuMindProperties properties) {
        this.properties = properties;
    }

    public List<String> chunk(String text) {
        String normalized = text == null ? "" : text.replace("\r\n", "\n").replace('\r', '\n').trim();
        if (normalized.isBlank()) {
            throw new BadRequestException("Extracted document text is empty");
        }

        int maxCharacters = properties.ingestion().maxCharactersPerChunk();
        int overlap = properties.ingestion().chunkOverlapCharacters();
        if (overlap >= maxCharacters) {
            overlap = Math.max(0, maxCharacters / 10);
        }

        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < normalized.length()) {
            int tentativeEnd = Math.min(normalized.length(), start + maxCharacters);
            int end = adjustEnd(normalized, start, tentativeEnd);
            if (end <= start) {
                end = tentativeEnd;
            }
            String candidate = normalized.substring(start, end).trim();
            if (!candidate.isBlank()) {
                chunks.add(candidate);
            }
            if (end >= normalized.length()) {
                break;
            }
            start = Math.max(end - overlap, start + 1);
        }

        if (chunks.isEmpty()) {
            throw new BadRequestException("Unable to build chunks from document text");
        }
        return chunks;
    }

    private int adjustEnd(String text, int start, int tentativeEnd) {
        if (tentativeEnd >= text.length()) {
            return tentativeEnd;
        }

        int newline = text.lastIndexOf('\n', tentativeEnd);
        if (newline > start + 100) {
            return newline;
        }

        int space = text.lastIndexOf(' ', tentativeEnd);
        if (space > start + 50) {
            return space;
        }

        return tentativeEnd;
    }
}

