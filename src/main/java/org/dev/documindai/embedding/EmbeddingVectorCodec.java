package org.dev.documindai.embedding;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Component
public class EmbeddingVectorCodec {

    public String encode(List<Double> values) {
        return values.stream()
                .map(value -> String.format(Locale.ROOT, "%.8f", value))
                .reduce((left, right) -> left + "," + right)
                .orElse("");
    }

    public List<Double> decode(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return List.of();
        }
        return Arrays.stream(encoded.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(Double::parseDouble)
                .toList();
    }
}

