package com.gaspar.desk_help_ai.eval.io;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CasesReader {

    public static List<JsonNode> read(ObjectMapper objectMapper, Path path) throws IOException {

        List<JsonNode> cases = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    throw new IOException("Blank line in " + path + " at line " + lineNumber);
                }
                cases.add(objectMapper.readValue(line, JsonNode.class));
            }
        }
        return cases;
    }
}
