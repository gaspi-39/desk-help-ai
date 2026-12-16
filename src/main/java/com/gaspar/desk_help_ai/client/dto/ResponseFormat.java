package com.gaspar.desk_help_ai.client.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

public class ResponseFormat {

    private ResponseFormat() {
    }

    public static JsonNode jsonSchema(ObjectMapper objectMapper, String name, JsonNode schema) {
        ObjectNode responseFormat = objectMapper.createObjectNode();
        responseFormat.put("type", "json_schema");
        ObjectNode jsonSchema = responseFormat.putObject("json_schema");
        jsonSchema.put("name", name);
        jsonSchema.set("schema", schema);
        jsonSchema.put("strict", true);
        return responseFormat;
    }
}
