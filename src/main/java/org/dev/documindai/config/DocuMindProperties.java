package org.dev.documindai.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "documind")
@Validated
public record DocuMindProperties(
        Jwt jwt,
        Upload upload,
        Retrieval retrieval,
        Storage storage,
        Ingestion ingestion,
        Embedding embedding,
        Llm llm,
        Audit audit,
        Connector connector
) {

    public DocuMindProperties {
        jwt = jwt == null ? new Jwt("change-me-in-prod-change-me-in-prod", 3600L, 86400L, "documind-ai") : jwt;
        upload = upload == null ? new Upload(20, "pdf,doc,docx,txt,md,html") : upload;
        retrieval = retrieval == null ? new Retrieval(5, 1200, 200, 0.20d) : retrieval;
        storage = storage == null ? new Storage("./data/uploads") : storage;
        ingestion = ingestion == null ? new Ingestion(20000, 250, true) : ingestion;
        embedding = embedding == null ? new Embedding("google-gemini", "text-embedding-004", 768) : embedding;
        llm = llm == null ? new Llm("google-gemini", "gemini-1.5-flash", "text-embedding-004", null, null, 0.20d, 600) : llm;
        audit = audit == null ? new Audit(true, 50) : audit;
        connector = connector == null ? new Connector(3, 250L) : connector;
    }

    public record Jwt(
            @NotBlank String secret,
            @Min(300) long accessTokenSeconds,
            @Min(3600) long refreshTokenSeconds,
            @NotBlank String issuer
    ) {
    }

    public record Upload(
            @Min(1) int maxFileSizeMb,
            @NotBlank String allowedExtensions
    ) {
    }

    public record Retrieval(
            @Min(1) int topK,
            @Min(200) int chunkSize,
            @Min(0) int chunkOverlap,
            double minimumScore
    ) {
    }

    public record Storage(
            @NotBlank String uploadDir
    ) {
    }

    public record Ingestion(
            @Min(500) int maxCharactersPerChunk,
            @Min(0) int chunkOverlapCharacters,
            boolean deleteFileOnFailure
    ) {
    }

    public record Embedding(
            @NotBlank String provider,
            @NotBlank String model,
            @Min(32) int dimensions
    ) {
    }

    public record Llm(
            @NotBlank String provider,
            @NotBlank String chatModel,
            @NotBlank String embeddingModel,
            String apiKey,
            String baseUrl,
            double temperature,
            @Min(64) int maxOutputTokens
    ) {
    }

    public record Audit(
            boolean enabled,
            @Min(1) int recentLimit
    ) {
    }

    public record Connector(
            @Min(1) int syncMaxAttempts,
            @Min(0) long retryBackoffMillis
    ) {
    }
}

