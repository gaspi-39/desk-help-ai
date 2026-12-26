package com.gaspar.desk_help_ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.client.EmbeddingsClient;
import com.gaspar.desk_help_ai.client.dto.EmbeddingsClientRequest;
import com.gaspar.desk_help_ai.client.dto.EmbeddingsClientResult;

import java.io.IOException;

public class EmbeddingsService {

    private static final String DEFAULT_MODEL = "embeddinggemma";

    private final EmbeddingsClient client;
    private final String model;

    public EmbeddingsService(EmbeddingsClient client, String model) {
        this.client = client;
        this.model = model;
    }

    public static EmbeddingsService fromEnv(ObjectMapper objectMapper) {
        String model = System.getenv("EMBEDDINGS_MODEL");
        if (model == null || model.isBlank()) {
            model = DEFAULT_MODEL;
        }
        return new EmbeddingsService(EmbeddingsClient.fromEnv(objectMapper), model);
    }

    public double[] embed(String text) throws IOException, InterruptedException {
        EmbeddingsClientRequest request = new EmbeddingsClientRequest(model, new String[]{text});
        EmbeddingsClientResult result = client.send(request);
        return result.embeddings()[0];
    }

    public double cosine(double[] a, double[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("Embeddings must have the same length");
        }
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        double denominator = Math.sqrt(normA) * Math.sqrt(normB);
        if (denominator == 0.0) {
            throw new IllegalArgumentException("Cannot compute cosine for zero vector");
        }
        return dot / denominator;
    }
}
