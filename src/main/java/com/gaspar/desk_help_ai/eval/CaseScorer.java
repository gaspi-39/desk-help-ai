package com.gaspar.desk_help_ai.eval;

import com.fasterxml.jackson.databind.JsonNode;
import com.gaspar.desk_help_ai.domain.LeadTicket;
import com.gaspar.desk_help_ai.eval.dto.RawEvalRecord;
import com.gaspar.desk_help_ai.eval.dto.ScoredEvalRecord;
import com.gaspar.desk_help_ai.eval.dto.SummaryScore;
import com.gaspar.desk_help_ai.service.EmbeddingsService;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class CaseScorer {

    private static final double SIMILARITY_THRESHOLD = 0.8;

    private final EmbeddingsService embeddingsService;

    public CaseScorer(EmbeddingsService embeddingsService) {
        this.embeddingsService = embeddingsService;
    }

    public ScoredEvalRecord score(RawEvalRecord raw, JsonNode expectedCase, SummaryScore summaryScore)
            throws IOException, InterruptedException {
        LeadTicket expected = parseExpected(expectedCase);
        LeadTicket actual = raw.actual();

        boolean jsonParseOk = raw.rawOutput() != null && !raw.rawOutput().isNull();
        boolean schemaOk = actual != null;

        Map<String, ScoredEvalRecord.FieldResult> fieldResults = new LinkedHashMap<>();
        List<String> hallucinationFlags = new ArrayList<>();
        boolean casePassed = false;

        if (actual != null) {
            fieldResults.put("name", fieldResult(expected.name(), actual.name()));
            fieldResults.put("email", fieldResult(expected.email(), actual.email()));
            fieldResults.put("phone", fieldResult(expected.phone(), actual.phone()));
            fieldResults.put("requireHuman", fieldResult(
                    String.valueOf(expected.requireHuman()),
                    String.valueOf(actual.requireHuman())
            ));
            fieldResults.put("serviceInterested", fieldResult(
                    expected.serviceInterested(),
                    actual.serviceInterested(),
                    embeddingsService
            ));

            addHallucinationFlags(raw.message(), actual, hallucinationFlags);

            boolean allFieldsPass = fieldResults.values().stream().allMatch(ScoredEvalRecord.FieldResult::pass);
            boolean summaryPass = summaryScore == null || summaryScore.score() >= 2;
            casePassed = jsonParseOk && schemaOk && allFieldsPass
                    && hallucinationFlags.isEmpty() && summaryPass;
        }

        return new ScoredEvalRecord(
                raw.runId(),
                raw.caseId(),
                jsonParseOk,
                schemaOk,
                fieldResults,
                summaryScore == null ? null : summaryScore.score(),
                summaryScore == null ? null : summaryScore.reason(),
                hallucinationFlags,
                casePassed
        );
    }

    private LeadTicket parseExpected(JsonNode expectedCase) {
        JsonNode expected = expectedCase.path("expected");
        return new LeadTicket(
                textOrNull(expected, "name"),
                textOrNull(expected, "email"),
                textOrNull(expected, "phone"),
                textOrNull(expected, "serviceInterested"),
                expected.path("requireHuman").asBoolean(),
                textOrNull(expected, "summary")
        );
    }

    private String textOrNull(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isNull() || value.isMissingNode() ? null : value.asText();
    }

    private ScoredEvalRecord.FieldResult fieldResult(String expected, String actual) {
        return new ScoredEvalRecord.FieldResult(expected, actual, Objects.equals(expected, actual));
    }

    private ScoredEvalRecord.FieldResult fieldResult(String expected, String actual,
                                                    EmbeddingsService service)
            throws IOException, InterruptedException {
        if (expected == null || actual == null) {
            return new ScoredEvalRecord.FieldResult(expected, actual, false);
        }
        double[] expectedEmbedding = service.embed(expected);
        double[] actualEmbedding = service.embed(actual);
        double similarity = service.cosine(expectedEmbedding, actualEmbedding);
        return new ScoredEvalRecord.FieldResult(expected, actual, similarity >= SIMILARITY_THRESHOLD);
    }

    private void addHallucinationFlags(String message, LeadTicket actual, List<String> flags) {
        if (actual.email() != null && !message.contains(actual.email())) {
            flags.add("email_not_in_message");
        }
        if (actual.phone() != null && !message.contains(actual.phone())) {
            flags.add("phone_not_in_message");
        }
        if (actual.name() != null
                && !message.toLowerCase(Locale.ROOT).contains(actual.name().toLowerCase(Locale.ROOT))) {
            flags.add("name_not_in_message");
        }
    }
}
