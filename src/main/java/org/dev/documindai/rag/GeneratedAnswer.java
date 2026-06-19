package org.dev.documindai.rag;

public record GeneratedAnswer(
        String answer,
        boolean grounded,
        String provider,
        String model
) {
}

