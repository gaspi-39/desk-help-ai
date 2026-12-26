package com.gaspar.desk_help_ai.eval.runner;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.eval.RunComparator;
import com.gaspar.desk_help_ai.eval.dto.ComparisonReport;
import com.gaspar.desk_help_ai.eval.io.EnvReader;
import com.gaspar.desk_help_ai.eval.io.JsonlWriter;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
@Profile("compare")
public class CompareRunner implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) throws IOException {
        ObjectMapper objectMapper = new ObjectMapper();
        String baselineRunId = EnvReader.readRequired("EVAL_BASELINE_RUN_ID");
        String candidateRunId = EnvReader.readRequired("EVAL_CANDIDATE_RUN_ID");

        Path resultsDir = Path.of("evals", "results");
        Path baselinePath = resultsDir.resolve(baselineRunId + ".score.jsonl");
        Path candidatePath = resultsDir.resolve(candidateRunId + ".score.jsonl");
        Path comparePath = resultsDir.resolve(candidateRunId + "-vs-" + baselineRunId + ".compare.json");

        ComparisonReport report = new RunComparator().compare(
                objectMapper, baselinePath, candidatePath, baselineRunId, candidateRunId);

        Files.createDirectories(resultsDir);
        try (JsonlWriter writer = new JsonlWriter(objectMapper, comparePath)) {
            writer.append(report);
        }

        System.out.println("=== Compare " + baselineRunId + " -> " + candidateRunId + " ===");
        System.out.printf("Baseline: %d/%d | Candidate: %d/%d | Delta: %+.2f%%%n",
                report.baselinePassed(), report.baselineTotal(),
                report.candidatePassed(), report.candidateTotal(),
                report.passRateDelta() * 100);
        System.out.println("Regressions: " + report.regressions());
        System.out.println("Improvements: " + report.improvements());
        System.out.println("Accepted: " + report.accepted());
    }
}
