package com.gaspar.desk_help_ai.client.dto;

public record EmbeddingsClientResult(double[][] embeddings,
                                     long latencyMs,
                                     Integer promptTokens) {
}
