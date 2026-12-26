package com.gaspar.desk_help_ai.eval;

import com.fasterxml.jackson.databind.JsonNode;
import com.gaspar.desk_help_ai.client.dto.ChatCompletionResult;
import com.gaspar.desk_help_ai.domain.LeadTicket;
import com.gaspar.desk_help_ai.eval.dto.RawEvalRecord;
import com.gaspar.desk_help_ai.eval.dto.RunMetadata;

public class RawEvalRecordFactory {

    public static RawEvalRecord success(RunMetadata run,
                                        String caseId,
                                        String category,
                                        String message,
                                        JsonNode rawOutput,
                                        LeadTicket actual,
                                        ChatCompletionResult result) {
        return new RawEvalRecord(
                run.runId(),
                run.timestamp(),
                run.model(),
                run.promptVersion(),
                run.temperature(),
                caseId,
                category,
                message,
                rawOutput,
                actual,
                result.latencyMs(),
                result.promptTokens(),
                result.completionTokens(),
                result.totalTokens(),
                null
        );
    }

    public static RawEvalRecord failed(RunMetadata run,
                                       String caseId,
                                       String category,
                                       String message,
                                       long latencyMs,
                                       String errorType) {
        return new RawEvalRecord(
                run.runId(),
                run.timestamp(),
                run.model(),
                run.promptVersion(),
                run.temperature(),
                caseId,
                category,
                message,
                null,
                null,
                latencyMs,
                null,
                null,
                null,
                errorType
        );
    }
}
