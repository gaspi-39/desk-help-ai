package com.gaspar.desk_help_ai.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.client.dto.EmbeddingsClientRequest;
import com.gaspar.desk_help_ai.client.dto.EmbeddingsClientResult;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class EmbeddingsClient {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final JsonMapper jsonMapper;
    private final String apiUrl;

    public EmbeddingsClient(String apiUrl, ObjectMapper objectMapper) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.objectMapper = objectMapper;
        this.jsonMapper = new JsonMapper(objectMapper);
        this.apiUrl = apiUrl;
    }

    public static EmbeddingsClient fromEnv(ObjectMapper objectMapper) {
        String apiUrl = System.getenv("EMBEDDINGS_URL");
        return new EmbeddingsClient(apiUrl, objectMapper);
    }

    public EmbeddingsClientResult send(EmbeddingsClientRequest request) throws IOException, InterruptedException {
        if (apiUrl == null || apiUrl.isBlank()) {
            throw new IllegalStateException("EMBEDDINGS_URL is missing");
        }
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }

        String requestBody = jsonMapper.toJson(request);

        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .timeout(Duration.ofSeconds(300))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        long start = System.nanoTime();
        HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Embeddings API error: status=" + response.statusCode()
                    + " body=" + response.body());
        }

        return map(response, elapsedMs);
    }

    private EmbeddingsClientResult map(HttpResponse<String> response, long latencyMs) throws IOException {
        JsonNode body = objectMapper.readTree(response.body());
        double[][] embeddings = objectMapper.treeToValue(body.path("embeddings"), double[][].class);
        JsonNode promptTokensNode = body.path("prompt_eval_count");
        Integer promptTokens = promptTokensNode.isNumber() ? promptTokensNode.asInt() : null;
        return new EmbeddingsClientResult(embeddings, latencyMs, promptTokens);
    }
}
