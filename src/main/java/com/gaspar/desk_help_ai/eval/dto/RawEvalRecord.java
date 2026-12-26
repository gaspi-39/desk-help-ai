package com.gaspar.desk_help_ai.eval.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.gaspar.desk_help_ai.domain.LeadTicket;

public record RawEvalRecord(String runId,
                            String timestamp,
                            String model,
                            String promptVersion,
                            double temperature,
                            String caseId,
                            String category,
                            String message,
                            JsonNode rawOutput,
                            LeadTicket actual,
                            long latencyMs,
                            Integer tokensIn,
                            Integer tokensOut,
                            Integer totalTokens,
                            String errorType) {
}
