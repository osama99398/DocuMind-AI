# 05. Document Ingestion Flow

## Upload and Indexing Pipeline

```mermaid
sequenceDiagram
    participant Admin
    participant DocumentController
    participant DocumentService
    participant Storage as DocumentStorageService
    participant Extractor as TikaTextExtractionService
    participant Chunker as DocumentChunkingService
    participant Embedder as EmbeddingService
    participant DocRepo as KnowledgeDocumentRepository
    participant ChunkRepo as DocumentChunkRepository
    participant Audit as AuditService

    Admin->>DocumentController: POST /api/v1/documents (multipart)
    DocumentController->>DocumentService: upload(file, metadata, actor, traceId)
    DocumentService->>DocumentService: validate file + extension
    DocumentService->>Storage: store(file)
    Storage-->>DocumentService: stored file path + checksum
    DocumentService->>DocRepo: save document metadata
    DocumentService->>Extractor: extractText(file)
    Extractor-->>DocumentService: extracted text
    DocumentService->>Chunker: chunk(text)
    Chunker-->>DocumentService: chunk list
    loop for each chunk
        DocumentService->>Embedder: embedDocument(chunk)
        Embedder-->>DocumentService: vector
    end
    DocumentService->>ChunkRepo: save chunk entities
    DocumentService->>DocRepo: update status to INDEXED
    DocumentService->>Audit: recordDocumentUploaded(...)
    DocumentService-->>DocumentController: DocumentResponse
    DocumentController-->>Admin: API success response
```

## Failure Path

```mermaid
flowchart TD
    Start[Upload Started] --> Validate[Validate File]
    Validate --> Store[Store File]
    Store --> Extract[Extract Text]
    Extract --> Chunk[Chunk Text]
    Chunk --> Embed[Generate Embeddings]
    Embed --> Persist[Persist Chunks + Mark Indexed]

    note right of Embed
        Default runtime: Gemini `text-embedding-004`
        Fallback: local hashing embeddings
    end
    Persist --> Done[Success]

    Extract -->|failure| Fail[Mark Document Failed]
    Chunk -->|failure| Fail
    Embed -->|failure| Fail
    Fail --> Cleanup[Delete Stored File If Config Enabled]
    Cleanup --> Error[Return Error]
```

