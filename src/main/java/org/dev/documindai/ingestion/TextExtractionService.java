package org.dev.documindai.ingestion;

import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;

public interface TextExtractionService {

    String extractText(MultipartFile file);

    String extractText(Path path);
}

