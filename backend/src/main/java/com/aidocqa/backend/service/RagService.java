package com.aidocqa.backend.service;

import com.aidocqa.backend.entity.DocumentChunk;
import com.aidocqa.backend.repository.DocumentChunkRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RagService {

    private static final int TOP_K = 5;

    @Value("${ai.anthropic.api-key:}")
    private String anthropicApiKey;

    @Value("${ai.anthropic.model:claude-sonnet-4-6}")
    private String model;

    @Value("${ai.anthropic.max-tokens:1024}")
    private int maxTokens;

    private final DocumentChunkRepository chunkRepository;
    private final EmbeddingService embeddingService;
    private final WebClient.Builder webClientBuilder;
    private final Environment environment;

    public record RagResult(String answer, List<DocumentChunk> sourceChunks) {}

    public RagResult answer(Long documentId, String question) {
        List<DocumentChunk> relevantChunks = findRelevantChunks(documentId, question);
        String context = buildContext(relevantChunks);
        String prompt = buildPrompt(question, context);

        if (anthropicApiKey == null || anthropicApiKey.isBlank()) {
            return new RagResult(
                    "⚠️ AI chat is disabled — ANTHROPIC_API_KEY is not configured. " +
                    "To enable: set ANTHROPIC_API_KEY in your environment and restart. " +
                    "However, here are the most relevant excerpts from your document:\n\n" + context,
                    relevantChunks);
        }

        String answer = callClaudeApi(prompt);
        return new RagResult(answer, relevantChunks);
    }

    public Flux<String> answerStream(Long documentId, String question) {
        if (anthropicApiKey == null || anthropicApiKey.isBlank()) {
            return Flux.just("⚠️ AI chat is disabled — ANTHROPIC_API_KEY is not configured.");
        }
        List<DocumentChunk> relevantChunks = findRelevantChunks(documentId, question);
        String context = buildContext(relevantChunks);
        String prompt = buildPrompt(question, context);
        return callClaudeApiStream(prompt);
    }

    private List<DocumentChunk> findRelevantChunks(Long documentId, String question) {
        boolean isDev = isDevProfile();
        if (isDev) {
            log.info("Dev profile active — using fallback chunk retrieval (no pgvector)");
            return chunkRepository.findTopKDevFallback(documentId, TOP_K);
        }
        List<Double> queryEmbedding = embeddingService.generateEmbedding(question);
        return chunkRepository.findTopKSimilarChunks(documentId, embeddingToVector(queryEmbedding), TOP_K);
    }

    private boolean isDevProfile() {
        return Arrays.asList(environment.getActiveProfiles()).contains("dev");
    }

    private String buildContext(List<DocumentChunk> chunks) {
        StringBuilder sb = new StringBuilder();
        for (DocumentChunk chunk : chunks) {
            sb.append("[Page ").append(chunk.getPageNumber()).append("]\n");
            sb.append(chunk.getContent()).append("\n\n");
        }
        return sb.toString();
    }

    private String buildPrompt(String question, String context) {
        return """
                You are a helpful assistant that answers questions strictly based on the provided document context.
                If the answer is not found in the context, say "I couldn't find this information in the document."
                Do not make up or infer information beyond what is in the context.
                Always cite the page number when possible.

                DOCUMENT CONTEXT:
                %s

                QUESTION: %s

                ANSWER:
                """.formatted(context, question);
    }

    @SuppressWarnings("unchecked")
    private String callClaudeApi(String prompt) {
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "max_tokens", maxTokens,
                "messages", List.of(Map.of("role", "user", "content", prompt))
        );

        Map<String, Object> response = webClientBuilder.build()
                .post()
                .uri("https://api.anthropic.com/v1/messages")
                .header("x-api-key", anthropicApiKey)
                .header("anthropic-version", "2023-06-01")
                .header("Content-Type", "application/json")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        List<Map<String, Object>> content = (List<Map<String, Object>>) response.get("content");
        return (String) content.get(0).get("text");
    }

    private Flux<String> callClaudeApiStream(String prompt) {
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "max_tokens", maxTokens,
                "stream", true,
                "messages", List.of(Map.of("role", "user", "content", prompt))
        );

        return webClientBuilder.build()
                .post()
                .uri("https://api.anthropic.com/v1/messages")
                .header("x-api-key", anthropicApiKey)
                .header("anthropic-version", "2023-06-01")
                .header("Content-Type", "application/json")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToFlux(String.class)
                .filter(line -> line.startsWith("data:"))
                .map(line -> line.substring(5).trim())
                .filter(data -> !data.equals("[DONE]") && data.contains("\"text\""))
                .map(this::extractTextFromStreamEvent);
    }

    private String extractTextFromStreamEvent(String jsonData) {
        int textStart = jsonData.indexOf("\"text\":\"");
        if (textStart == -1) return "";
        textStart += 8;
        int textEnd = jsonData.indexOf("\"", textStart);
        return textEnd == -1 ? "" : jsonData.substring(textStart, textEnd)
                .replace("\\n", "\n").replace("\\\"", "\"");
    }

    private String embeddingToVector(List<Double> embedding) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < embedding.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(embedding.get(i));
        }
        sb.append("]");
        return sb.toString();
    }
}
