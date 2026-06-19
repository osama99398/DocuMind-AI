package org.dev.documindai.rag;

import org.dev.documindai.config.DocuMindProperties;
import org.dev.documindai.retrieval.dto.SearchResultChunkResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Service
public class HeuristicAnswerGenerationService implements AnswerGenerationService {

    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "and", "are", "as", "at", "be", "by", "for", "from", "how", "i", "if", "in",
            "is", "it", "of", "on", "or", "the", "to", "was", "what", "when", "where", "who", "will",
            "with", "do", "does", "can", "you", "your", "our", "about", "this", "that", "than", "then"
    );

    private static final Pattern SENTENCE_BREAKS = Pattern.compile("(?<=[.!?])\\s+|\\R+");
    private static final String NO_CONTEXT_ANSWER = "I couldn't find enough grounded information in the indexed documents to answer that confidently. Please refine the question or upload a more relevant document.";

    private final DocuMindProperties properties;

    public HeuristicAnswerGenerationService(DocuMindProperties properties) {
        this.properties = properties;
    }

    @Override
    public GeneratedAnswer generate(AnswerGenerationRequest request) {
        if (request.matches() == null || request.matches().isEmpty()) {
            return new GeneratedAnswer(NO_CONTEXT_ANSWER, false, properties.llm().provider(), properties.llm().chatModel());
        }

        List<String> keywords = extractKeywords(request.question());
        List<RankedSentence> candidates = rankSentences(request.question(), request.matches(), keywords);
        String answer = composeAnswer(candidates, request.matches());
        boolean grounded = !NO_CONTEXT_ANSWER.equals(answer);
        return new GeneratedAnswer(answer, grounded, properties.llm().provider(), properties.llm().chatModel());
    }

    private List<RankedSentence> rankSentences(
            String question,
            List<SearchResultChunkResponse> matches,
            List<String> keywords
    ) {
        List<RankedSentence> rankedSentences = new ArrayList<>();
        boolean numericQuestion = containsNumericIntent(question);

        for (SearchResultChunkResponse match : matches) {
            for (String sentence : splitSentences(match.content())) {
                String normalized = normalizeWhitespace(sentence);
                if (normalized.isBlank()) {
                    continue;
                }
                double score = (match.similarityScore() * 100.0d) + keywordOverlap(normalized, keywords) * 15.0d;
                if (numericQuestion && normalized.matches(".*\\d.*")) {
                    score += 8.0d;
                }
                rankedSentences.add(new RankedSentence(normalized, score));
            }
        }

        return rankedSentences.stream()
                .sorted(Comparator.comparingDouble(RankedSentence::score).reversed())
                .toList();
    }

    private String composeAnswer(List<RankedSentence> candidates, List<SearchResultChunkResponse> matches) {
        LinkedHashSet<String> uniqueSentences = new LinkedHashSet<>();
        for (RankedSentence candidate : candidates) {
            if (candidate.score() <= 0) {
                continue;
            }
            uniqueSentences.add(ensureSentenceEnding(candidate.sentence()));
            if (uniqueSentences.size() == 3) {
                break;
            }
        }

        if (uniqueSentences.isEmpty()) {
            for (SearchResultChunkResponse match : matches) {
                for (String sentence : splitSentences(match.content())) {
                    String normalized = normalizeWhitespace(sentence);
                    if (!normalized.isBlank()) {
                        uniqueSentences.add(ensureSentenceEnding(normalized));
                    }
                    if (uniqueSentences.size() == 2) {
                        break;
                    }
                }
                if (uniqueSentences.size() == 2) {
                    break;
                }
            }
        }

        if (uniqueSentences.isEmpty()) {
            return NO_CONTEXT_ANSWER;
        }

        return String.join(" ", uniqueSentences);
    }

    private List<String> extractKeywords(String question) {
        return normalizeWhitespace(question)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9 ]", " ")
                .lines()
                .findFirst()
                .stream()
                .flatMap(line -> Stream.of(line.split("\\s+")))
                .filter(token -> token.length() >= 3)
                .filter(token -> !STOP_WORDS.contains(token))
                .distinct()
                .toList();
    }

    private int keywordOverlap(String sentence, List<String> keywords) {
        String normalized = sentence.toLowerCase(Locale.ROOT);
        return (int) keywords.stream().filter(normalized::contains).count();
    }

    private boolean containsNumericIntent(String question) {
        String normalized = question.toLowerCase(Locale.ROOT);
        return normalized.contains("how many")
                || normalized.contains("how much")
                || normalized.contains("number")
                || normalized.contains("days")
                || normalized.contains("minutes")
                || normalized.contains("hours");
    }

    private List<String> splitSentences(String content) {
        return List.of(SENTENCE_BREAKS.split(content));
    }

    private String normalizeWhitespace(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    private String ensureSentenceEnding(String sentence) {
        if (sentence.endsWith(".") || sentence.endsWith("!") || sentence.endsWith("?")) {
            return sentence;
        }
        return sentence + ".";
    }

    private record RankedSentence(String sentence, double score) {
    }
}


