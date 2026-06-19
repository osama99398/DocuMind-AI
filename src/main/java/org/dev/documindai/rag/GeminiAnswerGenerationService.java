package org.dev.documindai.rag;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.model.output.Response;
import org.dev.documindai.config.DocuMindProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

@Service
public class GeminiAnswerGenerationService {

    private static final Logger log = LoggerFactory.getLogger(GeminiAnswerGenerationService.class);

    private final DocuMindProperties properties;

    public GeminiAnswerGenerationService(DocuMindProperties properties) {
        this.properties = properties;
    }

    public GeneratedAnswer generate(AnswerGenerationRequest request) {
        GoogleAiGeminiChatModel chatModel = GoogleAiGeminiChatModel.builder()
                .apiKey(properties.llm().apiKey())
                .modelName(properties.llm().chatModel())
                .temperature(properties.llm().temperature())
                .maxOutputTokens(properties.llm().maxOutputTokens())
                .timeout(Duration.ofSeconds(60))
                .build();

        Response<dev.langchain4j.data.message.AiMessage> response = chatModel.generate(List.of(
                SystemMessage.from(request.prompt().systemPrompt()),
                UserMessage.from(request.prompt().userPrompt())
        ));

        String answer = normalizeAnswer(response.content().text());
        if (answer.isBlank()) {
            throw new IllegalStateException("Gemini returned an empty answer");
        }

        boolean grounded = isGrounded(answer, request.matches());
        log.info("Gemini answer generated: model={}, grounded={}, hasMatches={}",
                properties.llm().chatModel(), grounded, request.matches() != null && !request.matches().isEmpty());

        return new GeneratedAnswer(answer, grounded, "google-gemini", properties.llm().chatModel());
    }

    private boolean isGrounded(String answer, List<?> matches) {
        if (matches == null || matches.isEmpty()) {
            return false;
        }

        String normalized = answer.toLowerCase(Locale.ROOT);
        return !(normalized.contains("insufficient context")
                || normalized.contains("not enough information")
                || normalized.contains("don't have enough information")
                || normalized.contains("couldn't find enough grounded information")
                || normalized.contains("cannot determine from the provided context"));
    }

    private String normalizeAnswer(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }
}

