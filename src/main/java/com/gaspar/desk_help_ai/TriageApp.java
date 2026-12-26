package com.gaspar.desk_help_ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.service.CaseTriageService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
@Profile("!eval & !score & !report & !compare & !test")
public class TriageApp implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        CaseTriageService caseTriageService = new CaseTriageService(objectMapper);

        JsonNode cases = readCases(objectMapper);
        JsonNode selectedCase = cases.get(0);

        caseTriageService.processCase(selectedCase);
    }

    private static JsonNode readCases(ObjectMapper objectMapper) throws IOException {
        try (InputStream inputStream = TriageApp.class.getResourceAsStream("/cases.json")) {
            if (inputStream == null) {
                throw new IOException("Resource not found: /cases.json");
            }
            return objectMapper.readTree(inputStream);
        }
    }
}
