package org.dev.documindai.document;

import org.dev.documindai.common.exception.BadRequestException;
import org.dev.documindai.common.exception.ResourceNotFoundException;
import org.dev.documindai.config.DocuMindProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class DocumentStorageService {

    private final DocuMindProperties properties;

    public DocumentStorageService(DocuMindProperties properties) {
        this.properties = properties;
    }

    public StoredFile store(MultipartFile file) {
        try {
            Path root = Path.of(properties.storage().uploadDir()).toAbsolutePath().normalize();
            Files.createDirectories(root);

            String originalFilename = file.getOriginalFilename() == null ? "document" : Path.of(file.getOriginalFilename()).getFileName().toString();
            String storedFilename = buildStoredFilename(originalFilename);
            Path target = root.resolve(storedFilename);

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }

            String checksum = sha256(target);
            return new StoredFile(target.toString(), checksum, file.getSize());
        } catch (IOException exception) {
            throw new BadRequestException("Failed to store uploaded document");
        }
    }

    public void deleteIfExists(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(Path.of(storagePath));
        } catch (IOException ignored) {
        }
    }

    public Path resolveExisting(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) {
            throw new ResourceNotFoundException("Stored document path is missing");
        }
        Path path = Path.of(storagePath).toAbsolutePath().normalize();
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("Stored document file not found: " + path);
        }
        return path;
    }

    private String buildStoredFilename(String originalFilename) {
        String timestamp = OffsetDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return timestamp + "-" + UUID.randomUUID() + "-" + originalFilename;
    }

    private String sha256(Path path) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] content = Files.readAllBytes(path);
            return HexFormat.of().formatHex(digest.digest(content));
        } catch (IOException exception) {
            throw new BadRequestException("Failed to read stored document for checksum calculation");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
        }
    }

    public record StoredFile(
            String storagePath,
            String checksumSha256,
            long fileSizeBytes
    ) {
    }
}

