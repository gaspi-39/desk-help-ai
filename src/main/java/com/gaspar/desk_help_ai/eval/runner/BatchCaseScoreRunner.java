package com.gaspar.desk_help_ai.eval.runner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.eval.CaseScorer;
import com.gaspar.desk_help_ai.eval.dto.RawEvalRecord;
import com.gaspar.desk_help_ai.eval.dto.ScoredEvalRecord;
import com.gaspar.desk_help_ai.eval.io.CasesReader;
import com.gaspar.desk_help_ai.eval.io.EnvReader;
import com.gaspar.desk_help_ai.eval.io.JsonlWriter;
import com.gaspar.desk_help_ai.service.EmbeddingsService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("score")
public class BatchCaseScoreRunner implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) throws IOException, InterruptedException {

        ObjectMapper objectMapper = new ObjectMapper();
        EmbeddingsService embeddingsService = EmbeddingsService.fromEnv(objectMapper);
        CaseScorer scorer = new CaseScorer(embeddingsService);

        String runId = EnvReader.readRequired("EVAL_RUN_ID");

        Path resultsDir = Path.of("evals", "results");
        Path rawPath = resultsDir.resolve(runId + ".raw.jsonl");
        Path scorePath = resultsDir.resolve(runId + ".score.jsonl");
        Path baseCasesPath = Path.of("evals", "cases.jsonl");

        List<JsonNode> rawRecords = CasesReader.read(objectMapper, rawPath);
        List<JsonNode> baseCases = CasesReader.read(objectMapper, baseCasesPath);
        Map<String, JsonNode> casesById = new HashMap<>();
        for (JsonNode baseCase : baseCases) {
            casesById.put(baseCase.path("id").asText(), baseCase);
        }
        System.out.println("Loaded raw records: " + rawRecords.size());

        Files.createDirectories(resultsDir);
        try (JsonlWriter writer = new JsonlWriter(objectMapper, scorePath)) {
            for (JsonNode rawNode : rawRecords) {
                RawEvalRecord raw = objectMapper.treeToValue(rawNode, RawEvalRecord.class);
                JsonNode expectedCase = casesById.get(raw.caseId());
                if (expectedCase == null) {
                    throw new IOException("No base case found for caseId=" + raw.caseId());
                }
                ScoredEvalRecord scored = scorer.score(raw, expectedCase);
                writer.append(scored);
            }
        }

        System.out.println("Batch scoring finished. runId=" + runId + " scored=" + rawRecords.size());
    }
}
