package org.dev.documindai.ingestion;

import org.apache.tika.Tika;
import org.dev.documindai.common.exception.BadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class TikaTextExtractionService implements TextExtractionService {

    private final Tika tika = new Tika();

    @Override
    public String extractText(MultipartFile file) {
        try {
            return tika.parseToString(file.getInputStream()).trim();
        } catch (IOException exception) {
            throw new BadRequestException("Failed to extract text from document");
        } catch (Exception exception) {
            throw new BadRequestException("Unsupported or unreadable document content");
        }
    }

    @Override
    public String extractText(Path path) {
        try (var inputStream = Files.newInputStream(path)) {
            return tika.parseToString(inputStream).trim();
        } catch (IOException exception) {
            throw new BadRequestException("Failed to extract text from stored document");
        } catch (Exception exception) {
            throw new BadRequestException("Unsupported or unreadable stored document content");
        }
    }
}

