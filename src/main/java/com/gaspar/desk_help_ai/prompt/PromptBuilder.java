package com.gaspar.desk_help_ai.prompt;

import com.gaspar.desk_help_ai.client.dto.ChatMessage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class PromptBuilder {

    private static final String BASE_PATH = "/prompts-v1/";

    public List<ChatMessage> build(String message) throws IOException {
        String systemPrompt = readResource(BASE_PATH + "system.txt");
        String userTemplate = readResource(BASE_PATH + "user.txt");
        String userPrompt = userTemplate.replace("{{message}}", message);

        return List.of(
                new ChatMessage("system", systemPrompt),
                new ChatMessage("user", userPrompt)
        );
    }

    private String readResource(String path) throws IOException {
        try (InputStream inputStream = PromptBuilder.class.getResourceAsStream(path)) {
            if (inputStream == null) {
                throw new IOException("Resource not found: " + path);
            }
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
