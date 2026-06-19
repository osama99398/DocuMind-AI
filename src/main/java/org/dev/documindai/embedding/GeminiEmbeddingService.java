package org.dev.documindai.embedding;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.dev.documindai.config.DocuMindProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class GeminiEmbeddingService implements EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(GeminiEmbeddingService.class);
    private static final String DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com";

    private final DocuMindProperties properties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Autowired
    public GeminiEmbeddingService(DocuMindProperties properties) {
        this(
                properties,
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(20))
                        .build(),
                new ObjectMapper()
        );
    }

    GeminiEmbeddingService(DocuMindProperties properties, HttpClient httpClient, ObjectMapper objectMapper) {
        this.properties = properties;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<Double> embed(String text) {
        return embed(text, "SEMANTIC_SIMILARITY");
    }

    @Override
    public List<Double> embedQuery(String text) {
        return embed(text, "RETRIEVAL_QUERY");
    }

    @Override
    public List<Double> embedDocument(String text) {
        return embed(text, "RETRIEVAL_DOCUMENT");
    }

    @Override
    public int dimensions() {
        return properties.embedding().dimensions();
    }

    @Override
    public String modelName() {
        return properties.embedding().model();
    }

    private List<Double> embed(String text, String taskType) {
        String normalized = normalize(text);
        if (normalized.isBlank()) {
            return zeroVector(dimensions());
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(buildUri())
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(new GeminiEmbeddingRequest(
                            new GeminiContent(List.of(new GeminiPart(normalized))),
                            taskType,
                            dimensions()
                    ))))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Gemini embedding request failed with status "
                        + response.statusCode() + ": " + abbreviate(response.body()));
            }

            GeminiEmbeddingResponse body = objectMapper.readValue(response.body(), GeminiEmbeddingResponse.class);
            if (body.embedding() == null || body.embedding().values() == null || body.embedding().values().isEmpty()) {
                throw new IllegalStateException("Gemini embedding response did not contain vector values");
            }

            List<Double> normalizedVector = normalizeVector(body.embedding().values());
            log.debug("Gemini embedding generated: model={}, taskType={}, dimensions={}",
                    modelName(), taskType, normalizedVector.size());
            return normalizedVector;
        } catch (IOException | InterruptedException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("Failed to generate Gemini embedding", exception);
        }
    }

    private URI buildUri() {
        String baseUrl = properties.llm().baseUrl();
        String normalizedBaseUrl = (baseUrl == null || baseUrl.isBlank() ? DEFAULT_BASE_URL : baseUrl).replaceAll("/+$", "");
        String encodedModel = URLEncoder.encode(modelName(), StandardCharsets.UTF_8);
        String encodedApiKey = URLEncoder.encode(properties.llm().apiKey(), StandardCharsets.UTF_8);
        return URI.create(normalizedBaseUrl + "/v1beta/models/" + encodedModel + ":embedContent?key=" + encodedApiKey);
    }

    private String normalize(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ");
    }

    private List<Double> normalizeVector(List<Double> values) {
        double norm = 0.0d;
        for (Double value : values) {
            double safeValue = value == null ? 0.0d : value;
            norm += safeValue * safeValue;
        }
        norm = Math.sqrt(norm);

        List<Double> normalizedValues = new ArrayList<>(values.size());
        if (norm == 0.0d) {
            for (int index = 0; index < values.size(); index++) {
                normalizedValues.add(0.0d);
            }
            return normalizedValues;
        }

        for (Double value : values) {
            double safeValue = value == null ? 0.0d : value;
            normalizedValues.add(safeValue / norm);
        }
        return normalizedValues;
    }

    private List<Double> zeroVector(int dimensions) {
        List<Double> values = new ArrayList<>(dimensions);
        for (int i = 0; i < dimensions; i++) {
            values.add(0.0d);
        }
        return values;
    }

    private String abbreviate(String value) {
        String normalized = value == null ? "" : value.trim().replaceAll("\\s+", " ");
        if (normalized.length() <= 240) {
            return normalized;
        }
        return normalized.substring(0, 240) + "...";
    }

    private record GeminiEmbeddingRequest(
            GeminiContent content,
            String taskType,
            Integer outputDimensionality
    ) {
    }

    private record GeminiContent(List<GeminiPart> parts) {
    }

    private record GeminiPart(String text) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GeminiEmbeddingResponse(GeminiEmbedding embedding) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GeminiEmbedding(List<Double> values) {
    }
}



