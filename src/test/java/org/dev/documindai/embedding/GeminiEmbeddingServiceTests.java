package org.dev.documindai.embedding;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.dev.documindai.config.DocuMindProperties;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeminiEmbeddingServiceTests {

    @Test
    void shouldCallGeminiEmbeddingEndpointForQueryAndDocumentEmbeddings() throws Exception {
        List<String> requestBodies = new CopyOnWriteArrayList<>();
        List<String> requestPaths = new CopyOnWriteArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1beta/models/text-embedding-004:embedContent", exchange ->
                handleEmbeddingRequest(exchange, requestBodies, requestPaths));
        server.start();

        try {
            GeminiEmbeddingService service = new GeminiEmbeddingService(
                    properties("http://localhost:" + server.getAddress().getPort(), "test-key", 2),
                    HttpClient.newHttpClient(),
                    new ObjectMapper()
            );

            List<Double> queryEmbedding = service.embedQuery("hello query");
            List<Double> documentEmbedding = service.embedDocument("hello document");

            assertEquals(2, queryEmbedding.size());
            assertEquals(0.6d, queryEmbedding.get(0), 1.0e-9);
            assertEquals(0.8d, queryEmbedding.get(1), 1.0e-9);
            assertEquals(queryEmbedding, documentEmbedding);
            assertTrue(requestPaths.stream().allMatch(path -> path.contains("key=test-key")));
            assertTrue(requestBodies.stream().anyMatch(body -> body.contains("\"taskType\":\"RETRIEVAL_QUERY\"")));
            assertTrue(requestBodies.stream().anyMatch(body -> body.contains("\"taskType\":\"RETRIEVAL_DOCUMENT\"")));
            assertTrue(requestBodies.stream().allMatch(body -> body.contains("\"outputDimensionality\":2")));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void shouldReturnZeroVectorForBlankInputWithoutCallingRemoteApi() {
        GeminiEmbeddingService service = new GeminiEmbeddingService(
                properties("http://localhost:1", "test-key", 3),
                HttpClient.newHttpClient(),
                new ObjectMapper()
        );

        List<Double> embedding = service.embedQuery("   ");

        assertEquals(List.of(0.0d, 0.0d, 0.0d), embedding);
    }

    private void handleEmbeddingRequest(HttpExchange exchange, List<String> requestBodies, List<String> requestPaths) throws IOException {
        requestPaths.add(exchange.getRequestURI().toString());
        requestBodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        byte[] response = "{\"embedding\":{\"values\":[3.0,4.0]}}".getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, response.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(response);
        }
    }

    private DocuMindProperties properties(String baseUrl, String apiKey, int dimensions) {
        return new DocuMindProperties(
                new DocuMindProperties.Jwt("change-me-in-prod-change-me-in-prod", 3600L, 86400L, "documind-ai"),
                new DocuMindProperties.Upload(20, "pdf,txt"),
                new DocuMindProperties.Retrieval(5, 1200, 200, 0.20d),
                new DocuMindProperties.Storage("./data/uploads"),
                new DocuMindProperties.Ingestion(20000, 250, true),
                new DocuMindProperties.Embedding("google-gemini", "text-embedding-004", dimensions),
                new DocuMindProperties.Llm("google-gemini", "gemini-1.5-flash", "text-embedding-004", apiKey, baseUrl, 0.2d, 600),
                new DocuMindProperties.Audit(true, 50),
                new DocuMindProperties.Connector(2, 0L)
        );
    }
}

