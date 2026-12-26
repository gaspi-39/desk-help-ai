package com.gaspar.desk_help_ai.eval.runner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.client.dto.TriageOutcome;
import com.gaspar.desk_help_ai.eval.RawEvalRecordFactory;
import com.gaspar.desk_help_ai.eval.dto.RawEvalRecord;
import com.gaspar.desk_help_ai.eval.dto.RunMetadata;
import com.gaspar.desk_help_ai.eval.io.JsonlWriter;
import com.gaspar.desk_help_ai.service.CaseTriageService;

import java.io.IOException;

public class CaseProcessingTask implements Runnable {

    private final CaseTriageService caseTriageService;
    private final JsonNode selectedCase;
    private final JsonlWriter jsonlWriter;
    private final ObjectMapper objectMapper;
    private final RunMetadata run;

    public CaseProcessingTask(CaseTriageService caseTriageService, JsonNode selectedCase, JsonlWriter jsonlWriter,
                              ObjectMapper objectMapper, RunMetadata run) {
        this.caseTriageService = caseTriageService;
        this.selectedCase = selectedCase;
        this.jsonlWriter = jsonlWriter;
        this.objectMapper = objectMapper;
        this.run = run;
    }

    @Override
    public void run() {
        String caseId = selectedCase.path("id").asText();
        String category = selectedCase.path("category").asText();
        String message = selectedCase.path("message").asText();
        String threadName = Thread.currentThread().getName();
        System.out.println("[" + threadName + "] Start case: " + caseId);

        long start = System.nanoTime();
        try {
            TriageOutcome out = caseTriageService.processCase(selectedCase);

            RawEvalRecord record = RawEvalRecordFactory.success(
                    run,
                    caseId,
                    category,
                    message,
                    objectMapper.readTree(out.result().content()),
                    out.ticket(),
                    out.result()
            );
            jsonlWriter.append(record);
            System.out.println("[" + threadName + "] Done case: " + caseId);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("[" + threadName + "] Interrupted case: " + caseId);

        } catch (Exception e) {
            long latencyMs = (System.nanoTime() - start) / 1_000_000;
            String errorType = e.getClass().getSimpleName();
            System.err.println("[" + threadName + "] Failed case: " + caseId + " - " + e.getMessage());

            RawEvalRecord record = RawEvalRecordFactory.failed(
                    run,
                    caseId,
                    category,
                    message,
                    latencyMs,
                    errorType
            );
            try {
                jsonlWriter.append(record);
            } catch (IOException writeError) {
                System.err.println("[" + threadName + "] Could not write failed record for case: " + caseId
                        + " - " + writeError.getMessage());
            }
        }
    }
}
