package com.gaspar.desk_help_ai.eval.runner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.eval.CaseScorer;
import com.gaspar.desk_help_ai.eval.dto.RawEvalRecord;
import com.gaspar.desk_help_ai.eval.dto.ScoredEvalRecord;
import com.gaspar.desk_help_ai.eval.dto.SummaryScore;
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
        Path summaryPath = resultsDir.resolve(runId + ".summary-scores.jsonl");
        Path baseCasesPath = Path.of("evals", "cases.jsonl");

        List<JsonNode> rawRecords = CasesReader.read(objectMapper, rawPath);
        List<JsonNode> baseCases = CasesReader.read(objectMapper, baseCasesPath);
        Map<String, JsonNode> casesById = new HashMap<>();
        for (JsonNode baseCase : baseCases) {
            casesById.put(baseCase.path("id").asText(), baseCase);
        }
        Map<String, SummaryScore> summaryByCaseId = readSummaryScores(objectMapper, summaryPath);

        System.out.println("Loaded raw records: " + rawRecords.size()
                + " | summary scores: " + summaryByCaseId.size());

        Files.createDirectories(resultsDir);
        try (JsonlWriter writer = new JsonlWriter(objectMapper, scorePath)) {
            for (JsonNode rawNode : rawRecords) {
                RawEvalRecord raw = objectMapper.treeToValue(rawNode, RawEvalRecord.class);
                JsonNode expectedCase = casesById.get(raw.caseId());
                if (expectedCase == null) {
                    throw new IOException("No base case found for caseId=" + raw.caseId());
                }
                ScoredEvalRecord scored = scorer.score(raw, expectedCase, summaryByCaseId.get(raw.caseId()));
                writer.append(scored);
            }
        }

        System.out.println("Batch scoring finished. runId=" + runId + " scored=" + rawRecords.size());
    }

    private Map<String, SummaryScore> readSummaryScores(ObjectMapper objectMapper, Path path) throws IOException {
        Map<String, SummaryScore> byCaseId = new HashMap<>();
        if (!Files.exists(path)) {
            return byCaseId;
        }
        for (JsonNode node : CasesReader.read(objectMapper, path)) {
            int score = node.path("score").asInt(-1);
            if (score < 0 || score > 2) {
                throw new IOException("summary score out of range 0-2 for caseId="
                        + node.path("caseId").asText() + " in " + path);
            }
            String caseId = node.path("caseId").asText();
            if (byCaseId.putIfAbsent(caseId, new SummaryScore(
                    caseId, score, node.path("reason").asText())) != null) {
                throw new IOException("Duplicate summary score for caseId=" + caseId + " in " + path);
            }
        }
        return byCaseId;
    }
}
