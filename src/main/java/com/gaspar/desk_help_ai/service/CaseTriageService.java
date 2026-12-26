package com.gaspar.desk_help_ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.client.ChatCompletionClient;
import com.gaspar.desk_help_ai.client.dto.*;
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

    public TriageOutcome processCase(JsonNode selectedCase) throws IOException, InterruptedException {
        String message = selectedCase.path("message").asText();
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Case " + selectedCase.path("id").asText() + " has no message");
        }
        List<ChatMessage> messages = promptBuilder.build(message);

        ChatCompletionRequest request = new ChatCompletionRequest(model, messages, 0.0, 1024, "minimal", responseFormat);

        ChatCompletionResult content = client.chat(request);

        LeadTicket ticket = leadTicketMapper.map(content.content());

        TriageOutcome out = new TriageOutcome(ticket, content);

        System.out.println("Case id: " + selectedCase.path("id").asText());
        System.out.println("Ticket: " + ticket);
        return out;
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
