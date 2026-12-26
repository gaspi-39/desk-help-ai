package com.gaspar.desk_help_ai.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.client.dto.ChatCompletionRequest;
import com.gaspar.desk_help_ai.client.dto.ChatCompletionResult;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ChatCompletionClient {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final JsonMapper jsonMapper;
    private final String apiUrl;
    private final String apiKey;

    public ChatCompletionClient(String apiUrl, String apiKey, ObjectMapper objectMapper) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.objectMapper = objectMapper;
        this.jsonMapper = new JsonMapper(objectMapper);
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
    }

    public static ChatCompletionClient fromEnv(ObjectMapper objectMapper) {
        String apiUrl = System.getenv("LLM_API_URL");
        String apiKey = System.getenv("LLM_API_KEY");
        return new ChatCompletionClient(apiUrl, apiKey, objectMapper);
    }

    public ChatCompletionResult chat(ChatCompletionRequest request) throws IOException, InterruptedException {
        if (apiUrl == null || apiUrl.isBlank()) {
            throw new IllegalStateException("LLM_API_URL is missing");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("LLM_API_KEY is missing");
        }
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }

        String requestBody = jsonMapper.toJson(request);

        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .timeout(Duration.ofSeconds(300))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        long start = System.nanoTime();
        HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;



        // METRICS (only for dev)
        System.out.println("LATENCY: " + elapsedMs);
        System.out.println("USAGE: " + objectMapper.readTree(response.body()).path("usage"));

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("LLM API error: status=" + response.statusCode() + " body=" + response.body());
        }

        ChatCompletionResult chatResult = this.map(response, elapsedMs);

        return chatResult;

    }

    private ChatCompletionResult map(HttpResponse<String> response, long ms) throws IOException {
        JsonNode body = objectMapper.readTree(response.body());

        String content = body
                .path("choices").path(0).path("message").path("content")
                .asText();

        JsonNode usage = body.path("usage");
        Integer promptTokens = readNullableInt(usage, "prompt_tokens");
        Integer completionTokens = readNullableInt(usage, "completion_tokens");
        Integer totalTokens = readNullableInt(usage, "total_tokens");

        return new ChatCompletionResult(content, ms, promptTokens, completionTokens, totalTokens);
    }

    private Integer readNullableInt(JsonNode parent, String fieldName) {
        JsonNode value = parent.path(fieldName);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        return value.asInt();
    }


}
