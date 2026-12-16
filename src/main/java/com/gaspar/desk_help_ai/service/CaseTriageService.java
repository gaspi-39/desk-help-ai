package com.gaspar.desk_help_ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.client.ChatCompletionClient;
import com.gaspar.desk_help_ai.client.dto.ChatCompletionRequest;
import com.gaspar.desk_help_ai.client.dto.ChatMessage;
import com.gaspar.desk_help_ai.client.dto.ResponseFormat;
import com.gaspar.desk_help_ai.domain.LeadTicket;
import com.gaspar.desk_help_ai.mapper.LeadTicketMapper;
import com.gaspar.desk_help_ai.prompt.PromptBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public class CaseTriageService {

    private final ObjectMapper objectMapper;
    private final PromptBuilder promptBuilder;
    private final LeadTicketMapper leadTicketMapper;
    private final ChatCompletionClient client;
    private final String model;
    private final JsonNode responseFormat;

    public CaseTriageService(ObjectMapper objectMapper) throws IOException {
        this.objectMapper = objectMapper;
        this.promptBuilder = new PromptBuilder();
        this.leadTicketMapper = new LeadTicketMapper(objectMapper, "/schema.json");
        this.client = ChatCompletionClient.fromEnv(objectMapper);
        this.model = requireModel();
        this.responseFormat = loadResponseFormat(objectMapper);
    }

    public LeadTicket processCase(JsonNode selectedCase) throws IOException, InterruptedException {
        String message = selectedCase.path("text").asText();
        List<ChatMessage> messages = promptBuilder.build(message);

        ChatCompletionRequest request = new ChatCompletionRequest(model, messages, 0.0, 1024, "minimal", responseFormat);

        String content = client.chat(request);
        System.out.println(content);

        LeadTicket ticket = leadTicketMapper.map(content);

        System.out.println("Case id: " + selectedCase.path("id").asText());
        System.out.println("Ticket: " + ticket);
        return ticket;
    }

    private static String requireModel() {
        String model = System.getenv("LLM_MODEL");
        if (model == null || model.isBlank()) {
            throw new IllegalStateException("LLM_MODEL is missing");
        }
        return model;
    }

    private static JsonNode loadResponseFormat(ObjectMapper objectMapper) throws IOException {
        try (InputStream inputStream = CaseTriageService.class.getResourceAsStream("/schema.json")) {
            if (inputStream == null) {
                throw new IOException("Resource not found: /schema.json");
            }
            JsonNode schemaNode = objectMapper.readTree(inputStream);
            return ResponseFormat.jsonSchema(objectMapper, "lead_ticket", schemaNode);
        }
    }
}
