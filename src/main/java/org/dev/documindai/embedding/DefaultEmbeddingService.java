package org.dev.documindai.embedding;

import org.dev.documindai.config.DocuMindProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;

@Primary
@Service
public class DefaultEmbeddingService implements EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(DefaultEmbeddingService.class);

    private final DocuMindProperties properties;
    private final HashingEmbeddingService hashingEmbeddingService;
    private final GeminiEmbeddingService geminiEmbeddingService;

    public DefaultEmbeddingService(
            DocuMindProperties properties,
            HashingEmbeddingService hashingEmbeddingService,
            GeminiEmbeddingService geminiEmbeddingService
    ) {
        this.properties = properties;
        this.hashingEmbeddingService = hashingEmbeddingService;
        this.geminiEmbeddingService = geminiEmbeddingService;
    }

    @Override
    public List<Double> embed(String text) {
        return delegate().embed(text);
    }

    @Override
    public List<Double> embedQuery(String text) {
        return delegate().embedQuery(text);
    }

    @Override
    public List<Double> embedDocument(String text) {
        return delegate().embedDocument(text);
    }

    @Override
    public int dimensions() {
        return delegate().dimensions();
    }

    @Override
    public String modelName() {
        return delegate().modelName();
    }

    private EmbeddingService delegate() {
        if (!isGeminiProvider()) {
            return hashingEmbeddingService;
        }
        if (properties.llm().apiKey() == null || properties.llm().apiKey().isBlank()) {
            log.warn("Gemini embeddings provider is selected but no API key is configured; falling back to local hashing embeddings");
            return hashingEmbeddingService;
        }
        return geminiEmbeddingService;
    }

    private boolean isGeminiProvider() {
        String provider = properties.embedding().provider();
        return "google-gemini".equalsIgnoreCase(provider) || "gemini".equalsIgnoreCase(provider);
    }
}

