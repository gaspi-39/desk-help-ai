package com.gaspar.desk_help_ai.client.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public record ChatCompletionRequest(
        String model,
        List<ChatMessage> messages,
        double temperature,
        int maxTokens,
        String reasoningEffort,
        JsonNode responseFormat
) {
}
