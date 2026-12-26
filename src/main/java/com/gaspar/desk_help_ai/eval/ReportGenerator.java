package com.gaspar.desk_help_ai.eval;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.eval.dto.EvalReport;
import com.gaspar.desk_help_ai.eval.io.CasesReader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportGenerator {

    private static final int TOP_FAILURES_LIMIT = 5;

    public EvalReport generate(ObjectMapper objectMapper, Path scorePath, Path rawPath, String runId)
            throws IOException {
        List<JsonNode> scores = CasesReader.read(objectMapper, scorePath);
        List<JsonNode> raws = CasesReader.read(objectMapper, rawPath);

        Map<String, JsonNode> rawByCaseId = new HashMap<>();
        for (JsonNode raw : raws) {
            String caseId = raw.path("caseId").asText();
            if (rawByCaseId.putIfAbsent(caseId, raw) != null) {
                throw new IOException("Duplicate raw record for caseId=" + caseId + " in " + rawPath);
            }
        }

        Map<String, EvalReport.CategoryStats> byCategory = new LinkedHashMap<>();
        Map<String, Integer> fieldFailures = new LinkedHashMap<>();
        Map<String, Integer> failureReasons = new HashMap<>();
        List<Double> latencies = new ArrayList<>();
        List<Integer> totalTokens = new ArrayList<>();
        int passedCases = 0;

        for (JsonNode score : scores) {
            String caseId = score.path("caseId").asText();
            JsonNode raw = rawByCaseId.get(caseId);
            if (raw == null) {
                throw new IOException("No raw record found for caseId=" + caseId);
            }

            String category = raw.path("category").asText();
            boolean passed = score.path("casePassed").asBoolean();
            if (passed) {
                passedCases++;
            }

            EvalReport.CategoryStats current = byCategory.getOrDefault(
                    category, new EvalReport.CategoryStats(0, 0, 0.0));
            int total = current.total() + 1;
            int categoryPassed = current.passed() + (passed ? 1 : 0);
            byCategory.put(category, new EvalReport.CategoryStats(
                    total, categoryPassed, (double) categoryPassed / total));

            collectFailures(score, raw, fieldFailures, failureReasons);

            long latency = raw.path("latencyMs").asLong();
            latencies.add((double) latency);

            JsonNode tokens = raw.path("totalTokens");
            if (!tokens.isNull() && !tokens.isMissingNode()) {
                totalTokens.add(tokens.asInt());
            }
        }

        int totalCases = scores.size();
        double passRate = totalCases == 0 ? 0.0 : (double) passedCases / totalCases;

        List<EvalReport.FailureCount> topFailures = failureReasons.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(TOP_FAILURES_LIMIT)
                .map(e -> new EvalReport.FailureCount(e.getKey(), e.getValue()))
                .toList();

        return new EvalReport(
                runId,
                totalCases,
                passedCases,
                passRate,
                byCategory,
                fieldFailures,
                topFailures,
                percentile(latencies, 0.50),
                percentile(latencies, 0.95),
                average(totalTokens)
        );
    }

    private void collectFailures(JsonNode score, JsonNode raw,
                                 Map<String, Integer> fieldFailures,
                                 Map<String, Integer> failureReasons) {
        JsonNode errorType = raw.path("errorType");
        if (!errorType.isNull() && !errorType.isMissingNode()) {
            add(failureReasons, "error:" + errorType.asText());
            return;
        }

        JsonNode fieldResults = score.path("fieldResults");
        fieldResults.fields().forEachRemaining(entry -> {
            boolean pass = entry.getValue().path("pass").asBoolean();
            if (!pass) {
                String field = entry.getKey();
                fieldFailures.merge(field, 1, Integer::sum);
                add(failureReasons, "field:" + field);
            }
        });

        JsonNode flags = score.path("hallucinationFlags");
        for (JsonNode flag : flags) {
            add(failureReasons, "hallucination:" + flag.asText());
        }
    }

    private void add(Map<String, Integer> counts, String key) {
        counts.merge(key, 1, Integer::sum);
    }

    private double percentile(List<Double> values, double p) {
        if (values.isEmpty()) {
            return 0.0;
        }
        List<Double> sorted = values.stream().sorted().toList();
        int index = (int) Math.floor(p * (sorted.size() - 1));
        return sorted.get(index);
    }

    private double average(List<Integer> values) {
        if (values.isEmpty()) {
            return 0.0;
        }
        return values.stream().mapToInt(Integer::intValue).average().orElse(0.0);
    }
}
