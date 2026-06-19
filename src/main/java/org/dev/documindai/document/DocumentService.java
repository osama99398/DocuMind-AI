package org.dev.documindai.document;

import org.dev.documindai.audit.AuditService;
import org.dev.documindai.common.exception.BadRequestException;
import org.dev.documindai.common.exception.ConflictException;
import org.dev.documindai.common.exception.ResourceNotFoundException;
import org.dev.documindai.config.DocuMindProperties;
import org.dev.documindai.document.DocumentStorageService.StoredFile;
import org.dev.documindai.document.dto.DocumentChunkResponse;
import org.dev.documindai.document.dto.DocumentResponse;
import org.dev.documindai.document.dto.DocumentSummaryResponse;
import org.dev.documindai.document.dto.DocumentUploadRequest;
import org.dev.documindai.embedding.EmbeddingService;
import org.dev.documindai.embedding.EmbeddingVectorCodec;
import org.dev.documindai.ingestion.DocumentChunkingService;
import org.dev.documindai.ingestion.TextExtractionService;
import org.dev.documindai.security.AuthenticatedUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final KnowledgeDocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final DocumentStorageService storageService;
    private final TextExtractionService textExtractionService;
    private final DocumentChunkingService chunkingService;
    private final EmbeddingService embeddingService;
    private final EmbeddingVectorCodec vectorCodec;
    private final DocuMindProperties properties;
    private final AuditService auditService;

    public DocumentService(
            KnowledgeDocumentRepository documentRepository,
            DocumentChunkRepository chunkRepository,
            DocumentStorageService storageService,
            TextExtractionService textExtractionService,
            DocumentChunkingService chunkingService,
            EmbeddingService embeddingService,
            EmbeddingVectorCodec vectorCodec,
            DocuMindProperties properties,
            AuditService auditService
    ) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.storageService = storageService;
        this.textExtractionService = textExtractionService;
        this.chunkingService = chunkingService;
        this.embeddingService = embeddingService;
        this.vectorCodec = vectorCodec;
        this.properties = properties;
        this.auditService = auditService;
    }

    @Transactional
    public DocumentResponse upload(
            MultipartFile file,
            DocumentUploadRequest request,
            AuthenticatedUser authenticatedUser,
            String traceId
    ) {
        long startedAt = System.nanoTime();
        validateFile(file);
        validateExtension(file.getOriginalFilename());

        StoredFile storedFile = storageService.store(file);
        if (documentRepository.existsByChecksumSha256(storedFile.checksumSha256())) {
            storageService.deleteIfExists(storedFile.storagePath());
            throw new ConflictException("This document has already been uploaded");
        }

        KnowledgeDocument document = new KnowledgeDocument(
                request.title().trim(),
                safeFilename(file.getOriginalFilename()),
                file.getContentType() == null ? "application/octet-stream" : file.getContentType(),
                request.category(),
                authenticatedUser.getUsername(),
                storedFile.storagePath(),
                storedFile.checksumSha256(),
                storedFile.fileSizeBytes()
        );
        document.markProcessing();
        KnowledgeDocument saved = documentRepository.save(document);

        try {
            String text = textExtractionService.extractText(file);
            List<String> chunks = chunkingService.chunk(text);
            List<DocumentChunk> entities = createChunks(saved, chunks);
            chunkRepository.saveAll(entities);
            saved.markIndexed(text.length(), entities.size(), currentEmbeddingModel(), currentEmbeddingDimensions());
            auditService.recordDocumentUploaded(
                    authenticatedUser,
                    saved.getId(),
                    saved.getTitle(),
                    saved.getCategory().name(),
                    saved.getChunkCount(),
                    traceId
            );
            log.info("Document uploaded and indexed: documentId={}, title={}, category={}, chunks={}, traceId={}, durationMs={}",
                    saved.getId(),
                    saved.getTitle(),
                    saved.getCategory(),
                    saved.getChunkCount(),
                    traceId,
                    elapsedMillis(startedAt));
            return mapToDocumentResponse(saved, entities);
        } catch (RuntimeException exception) {
            saved.markFailed(exception.getMessage());
            if (properties.ingestion().deleteFileOnFailure()) {
                storageService.deleteIfExists(saved.getStoragePath());
            }
            log.warn("Document ingestion failed: title={}, uploadedBy={}, traceId={}, reason={}",
                    request.title(),
                    authenticatedUser.getUsername(),
                    traceId,
                    exception.getMessage());
            throw exception;
        }
    }

    @Transactional
    public DocumentResponse reindexDocument(UUID id, AuthenticatedUser authenticatedUser, String traceId) {
        long startedAt = System.nanoTime();
        KnowledgeDocument document = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found: " + id));

        document.markProcessing();
        try {
            String text = textExtractionService.extractText(storageService.resolveExisting(document.getStoragePath()));
            List<String> chunks = chunkingService.chunk(text);
            chunkRepository.deleteAllByDocumentId(id);
            List<DocumentChunk> entities = createChunks(document, chunks);
            chunkRepository.saveAll(entities);
            document.markIndexed(text.length(), entities.size(), currentEmbeddingModel(), currentEmbeddingDimensions());
            auditService.recordDocumentReindexed(
                    authenticatedUser,
                    document.getId(),
                    document.getTitle(),
                    document.getIndexedEmbeddingModel(),
                    document.getChunkCount(),
                    traceId
            );
            log.info("Document reindexed: documentId={}, title={}, actor={}, embeddingModel={}, chunks={}, traceId={}, durationMs={}",
                    document.getId(),
                    document.getTitle(),
                    authenticatedUser.getUsername(),
                    document.getIndexedEmbeddingModel(),
                    document.getChunkCount(),
                    traceId,
                    elapsedMillis(startedAt));
            return mapToDocumentResponse(document, entities);
        } catch (RuntimeException exception) {
            log.warn("Document reindex failed: documentId={}, title={}, actor={}, traceId={}, reason={}",
                    document.getId(),
                    document.getTitle(),
                    authenticatedUser.getUsername(),
                    traceId,
                    exception.getMessage());
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentSummaryResponse> listDocuments() {
        return documentRepository.findAll()
                .stream()
                .map(this::mapToSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse getDocument(UUID id) {
        KnowledgeDocument document = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found: " + id));
        return mapToDocumentResponse(document, chunkRepository.findAllByDocumentIdOrderByChunkIndexAsc(id));
    }

    @Transactional
    public void deleteDocument(UUID id, AuthenticatedUser authenticatedUser, String traceId) {
        KnowledgeDocument document = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found: " + id));
        String title = document.getTitle();
        chunkRepository.deleteAllByDocumentId(id);
        documentRepository.delete(document);
        storageService.deleteIfExists(document.getStoragePath());
        auditService.recordDocumentDeleted(authenticatedUser, id, title, traceId);
        log.info("Document deleted: documentId={}, title={}, actor={}, traceId={}",
                id,
                title,
                authenticatedUser.getUsername(),
                traceId);
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("A non-empty document file is required");
        }

        long maxBytes = properties.upload().maxFileSizeMb() * 1024L * 1024L;
        if (file.getSize() > maxBytes) {
            throw new BadRequestException("Uploaded document exceeds the configured size limit");
        }
    }

    private void validateExtension(String filename) {
        String extension = extensionOf(filename);
        List<String> allowed = List.of(properties.upload().allowedExtensions().toLowerCase(Locale.ROOT).split(","));
        if (extension.isBlank() || allowed.stream().noneMatch(allowedExtension -> allowedExtension.trim().equals(extension))) {
            throw new BadRequestException("Unsupported file extension: " + extension);
        }
    }

    private List<DocumentChunk> createChunks(KnowledgeDocument document, List<String> chunks) {
        List<DocumentChunk> entities = new ArrayList<>();
        int index = 0;
        for (String chunk : chunks) {
            String normalized = chunk.trim();
            if (!normalized.isBlank()) {
                DocumentChunk entity = new DocumentChunk(document, index++, normalized);
                entity.setEmbedding(
                        embeddingService.modelName(),
                        vectorCodec.encode(embeddingService.embedDocument(normalized))
                );
                entities.add(entity);
            }
        }
        return entities;
    }

    private DocumentResponse mapToDocumentResponse(KnowledgeDocument document, List<DocumentChunk> chunks) {
        return new DocumentResponse(
                document.getId(),
                document.getTitle(),
                document.getFilename(),
                document.getContentType(),
                document.getCategory(),
                document.getStatus(),
                document.getUploadedBy(),
                document.getFileSizeBytes(),
                document.getExtractedTextLength(),
                document.getChunkCount(),
                document.getIndexedEmbeddingModel(),
                document.getIndexedEmbeddingDimensions(),
                requiresReindex(document),
                document.getChecksumSha256(),
                document.getFailureReason(),
                document.getCreatedAt(),
                document.getUpdatedAt(),
                chunks.stream().map(this::mapChunk).toList()
        );
    }

    private DocumentSummaryResponse mapToSummary(KnowledgeDocument document) {
        return new DocumentSummaryResponse(
                document.getId(),
                document.getTitle(),
                document.getFilename(),
                document.getCategory(),
                document.getStatus(),
                document.getUploadedBy(),
                document.getFileSizeBytes(),
                document.getChunkCount(),
                document.getIndexedEmbeddingModel(),
                document.getIndexedEmbeddingDimensions(),
                requiresReindex(document),
                document.getCreatedAt(),
                document.getUpdatedAt()
        );
    }

    private DocumentChunkResponse mapChunk(DocumentChunk chunk) {
        return new DocumentChunkResponse(
                chunk.getId(),
                chunk.getChunkIndex(),
                chunk.getCharacterCount(),
                chunk.getContent(),
                chunk.getEmbeddingModel(),
                chunk.getSimilarityScore()
        );
    }

    private String extensionOf(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private String safeFilename(String originalFilename) {
        return originalFilename == null ? "document" : java.nio.file.Path.of(originalFilename).getFileName().toString();
    }

    private boolean requiresReindex(KnowledgeDocument document) {
        return document.requiresReindex(currentEmbeddingModel(), currentEmbeddingDimensions());
    }

    private String currentEmbeddingModel() {
        return embeddingService.modelName();
    }

    private int currentEmbeddingDimensions() {
        return embeddingService.dimensions();
    }

    private long elapsedMillis(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000L;
    }
}


