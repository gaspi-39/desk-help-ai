package com.gaspar.desk_help_ai.eval.runner;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaspar.desk_help_ai.eval.ReportGenerator;
import com.gaspar.desk_help_ai.eval.dto.EvalReport;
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
@Profile("report")
public class ReportRunner implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) throws IOException {
        ObjectMapper objectMapper = new ObjectMapper();
        String runId = EnvReader.readRequired("EVAL_RUN_ID");

        Path resultsDir = Path.of("evals", "results");
        Path rawPath = resultsDir.resolve(runId + ".raw.jsonl");
        Path scorePath = resultsDir.resolve(runId + ".score.jsonl");
        Path reportPath = resultsDir.resolve(runId + ".report.json");

        EvalReport report = new ReportGenerator().generate(objectMapper, scorePath, rawPath, runId);

        Files.createDirectories(resultsDir);
        try (JsonlWriter writer = new JsonlWriter(objectMapper, reportPath)) {
            writer.append(report);
        }

        System.out.println("=== Report runId=" + runId + " ===");
        System.out.printf("Pass rate: %d/%d (%.2f%%)%n", report.passedCases(), report.totalCases(),
                report.passRate() * 100);
        System.out.println("By category:");
        report.byCategory().forEach((category, stats) ->
                System.out.printf("  %-14s %d/%d (%.2f%%)%n", category, stats.passed(), stats.total(),
                        stats.passRate() * 100));
        System.out.println("Field failures: " + report.fieldFailures());
        System.out.println("Top failures: " + report.topFailures());
        System.out.printf("Latency p50=%.0fms p95=%.0fms | avg tokens=%.0f%n",
                report.latencyP50Ms(), report.latencyP95Ms(), report.avgTotalTokens());
    }
}
