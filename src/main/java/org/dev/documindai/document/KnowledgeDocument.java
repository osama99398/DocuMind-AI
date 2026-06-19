package org.dev.documindai.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class KnowledgeDocument {

    @Id
    private UUID id;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, length = 255)
    private String filename;

    @Column(name = "content_type", nullable = false, length = 150)
    private String contentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private DocumentCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DocumentStatus status;

    @Column(name = "uploaded_by", nullable = false, length = 100)
    private String uploadedBy;

    @Column(name = "storage_path", nullable = false, length = 500)
    private String storagePath;

    @Column(name = "checksum_sha256", nullable = false, unique = true, length = 64)
    private String checksumSha256;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    @Column(name = "extracted_text_length", nullable = false)
    private int extractedTextLength;

    @Column(name = "chunk_count", nullable = false)
    private int chunkCount;

    @Column(name = "indexed_embedding_model", length = 100)
    private String indexedEmbeddingModel;

    @Column(name = "indexed_embedding_dimensions")
    private Integer indexedEmbeddingDimensions;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected KnowledgeDocument() {
    }

    public KnowledgeDocument(
            String title,
            String filename,
            String contentType,
            DocumentCategory category,
            String uploadedBy,
            String storagePath,
            String checksumSha256,
            long fileSizeBytes
    ) {
        this.id = UUID.randomUUID();
        this.title = title;
        this.filename = filename;
        this.contentType = contentType;
        this.category = category;
        this.status = DocumentStatus.UPLOADED;
        this.uploadedBy = uploadedBy;
        this.storagePath = storagePath;
        this.checksumSha256 = checksumSha256;
        this.fileSizeBytes = fileSizeBytes;
        this.extractedTextLength = 0;
        this.chunkCount = 0;
    }

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (id == null) {
            id = UUID.randomUUID();
        }
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getFilename() {
        return filename;
    }

    public String getContentType() {
        return contentType;
    }

    public DocumentCategory getCategory() {
        return category;
    }

    public DocumentStatus getStatus() {
        return status;
    }

    public String getUploadedBy() {
        return uploadedBy;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public String getChecksumSha256() {
        return checksumSha256;
    }

    public long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public int getExtractedTextLength() {
        return extractedTextLength;
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public String getIndexedEmbeddingModel() {
        return indexedEmbeddingModel;
    }

    public Integer getIndexedEmbeddingDimensions() {
        return indexedEmbeddingDimensions;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void markProcessing() {
        this.status = DocumentStatus.PROCESSING;
        this.failureReason = null;
    }

    public void markIndexed(int extractedTextLength, int chunkCount, String indexedEmbeddingModel, int indexedEmbeddingDimensions) {
        this.status = DocumentStatus.INDEXED;
        this.extractedTextLength = extractedTextLength;
        this.chunkCount = chunkCount;
        this.indexedEmbeddingModel = indexedEmbeddingModel;
        this.indexedEmbeddingDimensions = indexedEmbeddingDimensions;
        this.failureReason = null;
    }

    public boolean requiresReindex(String currentEmbeddingModel, int currentEmbeddingDimensions) {
        if (status != DocumentStatus.INDEXED) {
            return false;
        }
        return indexedEmbeddingModel == null
                || indexedEmbeddingDimensions == null
                || !indexedEmbeddingModel.equalsIgnoreCase(currentEmbeddingModel)
                || indexedEmbeddingDimensions != currentEmbeddingDimensions;
    }

    public void markFailed(String failureReason) {
        this.status = DocumentStatus.FAILED;
        this.failureReason = failureReason;
    }
}

