package org.dev.documindai.embedding;

import java.util.List;

public interface EmbeddingService {

    List<Double> embed(String text);

    default List<Double> embedQuery(String text) {
        return embed(text);
    }

    default List<Double> embedDocument(String text) {
        return embed(text);
    }

    int dimensions();

    String modelName();
}

