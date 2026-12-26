package com.gaspar.desk_help_ai.eval.dto;

public record RunMetadata(String runId,
                          String timestamp,
                          String model,
                          String promptVersion,
                          double temperature) {
}
