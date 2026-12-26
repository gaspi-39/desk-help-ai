package com.gaspar.desk_help_ai.eval.dto;

import java.util.List;

public record ComparisonReport(String baselineRunId,
                               String candidateRunId,
                               int baselinePassed,
                               int baselineTotal,
                               int candidatePassed,
                               int candidateTotal,
                               double passRateDelta,
                               List<String> regressions,
                               List<String> improvements,
                               boolean accepted) {
}
