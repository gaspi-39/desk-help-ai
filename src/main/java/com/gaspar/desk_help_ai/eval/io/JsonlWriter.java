package com.gaspar.desk_help_ai.eval.io;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;

public class JsonlWriter implements Closeable {
    private final ObjectMapper objectMapper;
    private final BufferedWriter writer;

    public JsonlWriter(ObjectMapper objectMapper, Path path) throws IOException {
        this.objectMapper = objectMapper;
        this.writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    public synchronized void append(Object record) throws IOException {
        String json = objectMapper.writeValueAsString(record);
        writer.write(json);
        writer.newLine();
        writer.flush();
    }

    @Override
    public void close() throws IOException {
        writer.close();
    }
}
