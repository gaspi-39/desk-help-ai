package com.gaspar.desk_help_ai.eval.dto;

import java.util.List;
import java.util.Map;

public record EvalReport(String runId,
                         int totalCases,
                         int passedCases,
                         double passRate,
                         Map<String, CategoryStats> byCategory,
                         Map<String, Integer> fieldFailures,
                         List<FailureCount> topFailures,
                         double latencyP50Ms,
                         double latencyP95Ms,
                         double avgTotalTokens) {

    public record CategoryStats(int total, int passed, double passRate) {
    }

    public record FailureCount(String reason, int count) {
    }
}
