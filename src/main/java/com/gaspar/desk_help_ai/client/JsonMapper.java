package com.gaspar.desk_help_ai.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.gaspar.desk_help_ai.client.dto.ChatCompletionRequest;
import com.gaspar.desk_help_ai.client.dto.EmbeddingsClientRequest;

public class JsonMapper {

    private final ObjectMapper objectMapper;

    public JsonMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String toJson(ChatCompletionRequest request) {
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", request.model());
            body.put("temperature", request.temperature());
            body.put("max_tokens", request.maxTokens());
            if (request.reasoningEffort() != null) {
                body.put("reasoning_effort", request.reasoningEffort());
            }

            ArrayNode messagesNode = body.putArray("messages");
            request.messages().forEach(message -> {
                ObjectNode messageNode = messagesNode.addObject();
                messageNode.put("role", message.role());
                messageNode.put("content", message.content());
            });

            if (request.responseFormat() != null) {
                body.set("response_format", request.responseFormat());
            }

            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Failed to serialize chat request", e);
        }
    }

    public String toJson(EmbeddingsClientRequest request) {
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", request.model());

            ArrayNode inputsNode = body.putArray("input");

            for (String text: request.input()) {
                inputsNode.add(text);
            }

            return objectMapper.writeValueAsString(body);

        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Failed to serialize embedding request", e);
        }
    }
}
