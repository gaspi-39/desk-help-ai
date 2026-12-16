package com.gaspar.desk_help_ai.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.domain.LeadTicket;
import com.networknt.schema.Error;
import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class LeadTicketMapper {

    private final ObjectMapper objectMapper;
    private final Schema schema;

    public LeadTicketMapper(ObjectMapper objectMapper, String schemaResourcePath) throws IOException {
        this.objectMapper = objectMapper;
        this.schema = loadSchema(schemaResourcePath);
    }

    public LeadTicket map(String content) throws IOException {
        List<Error> errors = schema.validate(content, InputFormat.JSON);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException("JSON schema validation failed: " + errors);
        }

        LeadTicket ticket = objectMapper.readValue(content, LeadTicket.class);
        validateBusinessRules(ticket);
        return ticket;
    }

    private Schema loadSchema(String schemaResourcePath) throws IOException {
        try (InputStream inputStream = LeadTicketMapper.class.getResourceAsStream(schemaResourcePath)) {
            if (inputStream == null) {
                throw new IOException("Resource not found: " + schemaResourcePath);
            }
            String schemaJson = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            SchemaRegistry registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
            return registry.getSchema(schemaJson);
        }
    }

    private void validateBusinessRules(LeadTicket ticket) {
        if (ticket.summary() == null || ticket.summary().isBlank()) {
            throw new IllegalArgumentException("summary must not be blank");
        }
        boolean hasContact = ticket.email() != null || ticket.phone() != null;
        if (!hasContact && !ticket.requireHuman()) {
            throw new IllegalArgumentException("requireHuman must be true when no contact is present");
        }
    }
}
