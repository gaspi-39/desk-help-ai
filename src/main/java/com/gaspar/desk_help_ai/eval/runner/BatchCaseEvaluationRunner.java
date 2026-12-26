package com.gaspar.desk_help_ai.eval.runner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.eval.dto.RunMetadata;
import com.gaspar.desk_help_ai.eval.io.CasesReader;
import com.gaspar.desk_help_ai.eval.io.EnvReader;
import com.gaspar.desk_help_ai.eval.io.JsonlWriter;
import com.gaspar.desk_help_ai.service.CaseTriageService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Profile("eval")
public class BatchCaseEvaluationRunner implements ApplicationRunner {

    private static final int DEFAULT_POOL_SIZE = 5;
    private static final int DEFAULT_CASES_TO_PROCESS = 30;
    private static final int TERMINATION_TIMEOUT_MINUTES = 2;


    @Override
    public void run(ApplicationArguments args) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        CaseTriageService caseTriageService = new CaseTriageService(objectMapper);

        String runId = EnvReader.readRequired("EVAL_RUN_ID");
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        String model = EnvReader.readRequired("LLM_MODEL");
        String promptVersion = System.getenv().getOrDefault("EVAL_VARIANT", "v1");
        double temperature = 0.0;
        RunMetadata run = new RunMetadata(runId, timestamp, model, promptVersion, temperature);

        Path resultsDir = Path.of("evals", "results");
        Files.createDirectories(resultsDir);
        Path rawPath = resultsDir.resolve(runId + ".raw.jsonl");



        int poolSize = EnvReader.readInt("EVAL_POOL_SIZE", DEFAULT_POOL_SIZE);
        int casesToProcess = EnvReader.readInt("EVAL_CASES_TO_PROCESS", DEFAULT_CASES_TO_PROCESS);

        List<JsonNode> cases = CasesReader.read(objectMapper, Path.of("evals", "cases.jsonl"));
        int totalCases = Math.min(casesToProcess, cases.size());

        ExecutorService executor = Executors.newFixedThreadPool(poolSize);

        try (JsonlWriter writer = new JsonlWriter(objectMapper, rawPath)) {
            try {
                for (int i = 0; i < totalCases; i++) {
                    JsonNode selectedCase = cases.get(i);
                    executor.execute(new CaseProcessingTask(caseTriageService, selectedCase, writer, objectMapper, run));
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
        }

        System.out.println("Batch evaluation finished. runId=" + runId + " processed=" + totalCases);
    }

}
