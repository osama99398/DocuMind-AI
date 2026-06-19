package org.dev.documindai.embedding;

import org.dev.documindai.config.DocuMindProperties;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Service
public class HashingEmbeddingService implements EmbeddingService {

    private final DocuMindProperties properties;

    public HashingEmbeddingService(DocuMindProperties properties) {
        this.properties = properties;
    }

    @Override
    public List<Double> embed(String text) {
        int dimensions = dimensions();
        double[] vector = new double[dimensions];
        String normalized = text == null ? "" : text.toLowerCase(Locale.ROOT).trim();
        if (normalized.isBlank()) {
            return zeroVector(dimensions);
        }

        String[] tokens = normalized.split("\\s+");
        for (String token : tokens) {
            if (token.isBlank()) {
                continue;
            }
            int index = Math.floorMod(hash(token), dimensions);
            vector[index] += 1.0d;
        }

        normalize(vector);
        return toList(vector);
    }

    @Override
    public int dimensions() {
        return properties.embedding().dimensions();
    }

    @Override
    public String modelName() {
        return properties.embedding().model();
    }

    private int hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            String encoded = Base64.getEncoder().encodeToString(bytes);
            return encoded.hashCode();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
        }
    }

    private void normalize(double[] vector) {
        double norm = 0.0d;
        for (double value : vector) {
            norm += value * value;
        }
        norm = Math.sqrt(norm);
        if (norm == 0.0d) {
            return;
        }
        for (int i = 0; i < vector.length; i++) {
            vector[i] = vector[i] / norm;
        }
    }

    private List<Double> toList(double[] vector) {
        List<Double> values = new ArrayList<>(vector.length);
        for (double value : vector) {
            values.add(value);
        }
        return values;
    }

    private List<Double> zeroVector(int dimensions) {
        List<Double> values = new ArrayList<>(dimensions);
        for (int i = 0; i < dimensions; i++) {
            values.add(0.0d);
        }
        return values;
    }
}

