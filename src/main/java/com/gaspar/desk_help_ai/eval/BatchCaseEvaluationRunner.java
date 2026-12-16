package com.gaspar.desk_help_ai.eval;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.service.CaseTriageService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Component
@Profile("eval")
public class BatchCaseEvaluationRunner implements ApplicationRunner {

    private static final int DEFAULT_POOL_SIZE = 5;
    private static final int DEFAULT_CASES_TO_PROCESS = 8;
    private static final int TERMINATION_TIMEOUT_MINUTES = 5;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        CaseTriageService caseTriageService = new CaseTriageService(objectMapper);

        int poolSize = readIntFromEnv("EVAL_POOL_SIZE", DEFAULT_POOL_SIZE);
        int casesToProcess = readIntFromEnv("EVAL_CASES_TO_PROCESS", DEFAULT_CASES_TO_PROCESS);

        JsonNode cases = readCases(objectMapper);
        int totalCases = Math.min(casesToProcess, cases.size());

        ExecutorService executor = Executors.newFixedThreadPool(poolSize);
        try {
            for (int i = 0; i < totalCases; i++) {
                JsonNode selectedCase = cases.get(i);
                executor.execute(new CaseProcessingTask(caseTriageService, selectedCase));
            }
        } finally {
            executor.shutdown();
        }

        try {
            boolean finished = executor.awaitTermination(TERMINATION_TIMEOUT_MINUTES, TimeUnit.MINUTES);
            if (!finished) {
                System.err.println("Timeout: some evaluation tasks did not finish");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }

        System.out.println("Batch evaluation finished. Processed cases: " + totalCases);
    }

    private static JsonNode readCases(ObjectMapper objectMapper) throws IOException {
        try (InputStream inputStream = BatchCaseEvaluationRunner.class.getResourceAsStream("/cases.json")) {
            if (inputStream == null) {
                throw new IOException("Resource not found: /cases.json");
            }
            return objectMapper.readTree(inputStream);
        }
    }

    private static int readIntFromEnv(String name, int defaultValue) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(value);
            if (parsed <= 0) {
                throw new IllegalArgumentException(name + " must be greater than 0");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a valid integer", e);
        }
    }
}
