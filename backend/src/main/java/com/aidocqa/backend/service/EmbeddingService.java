package com.aidocqa.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmbeddingService {

    @Value("${ai.openai.api-key}")
    private String openAiApiKey;

    @Value("${ai.openai.embedding-model}")
    private String embeddingModel;

    private final WebClient.Builder webClientBuilder;

    @SuppressWarnings("unchecked")
    public List<Double> generateEmbedding(String text) {
        Map<String, Object> requestBody = Map.of(
                "input", text,
                "model", embeddingModel
        );

        Map<String, Object> response = webClientBuilder.build()
                .post()
                .uri("https://api.openai.com/v1/embeddings")
                .header("Authorization", "Bearer " + openAiApiKey)
                .header("Content-Type", "application/json")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        List<Map<String, Object>> data = (List<Map<String, Object>>) response.get("data");
        return (List<Double>) data.get(0).get("embedding");
    }
}
