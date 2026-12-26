package com.gaspar.desk_help_ai.eval;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.eval.dto.ComparisonReport;
import com.gaspar.desk_help_ai.eval.io.CasesReader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RunComparator {

    public ComparisonReport compare(ObjectMapper objectMapper,
                                    Path baselinePath,
                                    Path candidatePath,
                                    String baselineRunId,
                                    String candidateRunId) throws IOException {
        Map<String, Boolean> baseline = readPassByCaseId(objectMapper, baselinePath);
        Map<String, Boolean> candidate = readPassByCaseId(objectMapper, candidatePath);

        List<String> regressions = new ArrayList<>();
        List<String> improvements = new ArrayList<>();

        for (Map.Entry<String, Boolean> entry : baseline.entrySet()) {
            String caseId = entry.getKey();
            Boolean candidatePassed = candidate.get(caseId);
            if (candidatePassed == null) {
                throw new IOException("Candidate run is missing caseId=" + caseId);
            }
            if (entry.getValue() && !candidatePassed) {
                regressions.add(caseId);
            } else if (!entry.getValue() && candidatePassed) {
                improvements.add(caseId);
            }
        }

        int baselinePassed = countPassed(baseline);
        int candidatePassed = countPassed(candidate);
        double baselineRate = baseline.isEmpty() ? 0.0 : (double) baselinePassed / baseline.size();
        double candidateRate = candidate.isEmpty() ? 0.0 : (double) candidatePassed / candidate.size();

        boolean accepted = regressions.isEmpty() && candidateRate >= baselineRate;

        return new ComparisonReport(
                baselineRunId,
                candidateRunId,
                baselinePassed,
                baseline.size(),
                candidatePassed,
                candidate.size(),
                candidateRate - baselineRate,
                regressions,
                improvements,
                accepted
        );
    }

    private Map<String, Boolean> readPassByCaseId(ObjectMapper objectMapper, Path path) throws IOException {
        Map<String, Boolean> byCaseId = new HashMap<>();
        for (JsonNode node : CasesReader.read(objectMapper, path)) {
            String caseId = node.path("caseId").asText();
            if (byCaseId.putIfAbsent(caseId, node.path("casePassed").asBoolean()) != null) {
                throw new IOException("Duplicate caseId=" + caseId + " in " + path);
            }
        }
        return byCaseId;
    }

    private int countPassed(Map<String, Boolean> byCaseId) {
        return (int) byCaseId.values().stream().filter(Boolean::booleanValue).count();
    }
}
