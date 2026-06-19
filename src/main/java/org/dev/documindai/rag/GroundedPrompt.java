package org.dev.documindai.rag;

public record GroundedPrompt(
        String systemPrompt,
        String userPrompt
) {

    public String combinedPrompt() {
        return systemPrompt + System.lineSeparator() + System.lineSeparator() + userPrompt;
    }
}

