package com.gaspar.desk_help_ai.eval;

import com.fasterxml.jackson.databind.JsonNode;
import com.gaspar.desk_help_ai.service.CaseTriageService;

public class CaseProcessingTask implements Runnable {

    private final CaseTriageService caseTriageService;
    private final JsonNode selectedCase;

    public CaseProcessingTask(CaseTriageService caseTriageService, JsonNode selectedCase) {
        this.caseTriageService = caseTriageService;
        this.selectedCase = selectedCase;
    }

    @Override
    public void run() {
        String caseId = selectedCase.path("id").asText();
        String threadName = Thread.currentThread().getName();
        System.out.println("[" + threadName + "] Start case: " + caseId);

        try {
            caseTriageService.processCase(selectedCase);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("[" + threadName + "] Interrupted case: " + caseId);
            return;
        } catch (Exception e) {
            System.err.println("[" + threadName + "] Failed case: " + caseId + " - " + e.getMessage());
            return;
        }

        System.out.println("[" + threadName + "] Done case: " + caseId);
    }
}
