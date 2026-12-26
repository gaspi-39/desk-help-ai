package com.gaspar.desk_help_ai.client.dto;

public record ChatCompletionResult(
        String content,
        long latencyMs,
        Integer promptTokens,
        Integer completionTokens,
        Integer totalTokens
) {}