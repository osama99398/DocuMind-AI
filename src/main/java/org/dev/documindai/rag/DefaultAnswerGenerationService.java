package org.dev.documindai.rag;

import org.dev.documindai.config.DocuMindProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

@Service
@Primary
public class DefaultAnswerGenerationService implements AnswerGenerationService {

    private static final Logger log = LoggerFactory.getLogger(DefaultAnswerGenerationService.class);

    private final DocuMindProperties properties;
    private final HeuristicAnswerGenerationService heuristicAnswerGenerationService;
    private final GeminiAnswerGenerationService geminiAnswerGenerationService;

    public DefaultAnswerGenerationService(
            DocuMindProperties properties,
            HeuristicAnswerGenerationService heuristicAnswerGenerationService,
            GeminiAnswerGenerationService geminiAnswerGenerationService
    ) {
        this.properties = properties;
        this.heuristicAnswerGenerationService = heuristicAnswerGenerationService;
        this.geminiAnswerGenerationService = geminiAnswerGenerationService;
    }

    @Override
    public GeneratedAnswer generate(AnswerGenerationRequest request) {
        if (request.matches() == null || request.matches().isEmpty()) {
            return heuristicAnswerGenerationService.generate(request);
        }

        if (!isGeminiProvider()) {
            return heuristicAnswerGenerationService.generate(request);
        }

        if (properties.llm().apiKey() == null || properties.llm().apiKey().isBlank()) {
            log.warn("Gemini provider is selected but no API key is configured; falling back to local grounded answer generation");
            return heuristicAnswerGenerationService.generate(request);
        }

        try {
            return geminiAnswerGenerationService.generate(request);
        } catch (RuntimeException exception) {
            log.warn("Gemini answer generation failed; falling back to local grounded answer generation", exception);
            return heuristicAnswerGenerationService.generate(request);
        }
    }

    private boolean isGeminiProvider() {
        String provider = properties.llm().provider();
        return "google-gemini".equalsIgnoreCase(provider) || "gemini".equalsIgnoreCase(provider);
    }
}

