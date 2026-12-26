package com.gaspar.desk_help_ai.eval.dto;

import java.util.List;
import java.util.Map;

public record ScoredEvalRecord(String runId,
                               String caseId,
                               boolean jsonParseOk,
                               boolean schemaOk,
                               Map<String, FieldResult> fieldResults,
                               Integer summaryScore,
                               String summaryReason,
                               List<String> hallucinationFlags,
                               boolean casePassed) {

    public record FieldResult(String expected, String actual, boolean pass) {
    }
}
