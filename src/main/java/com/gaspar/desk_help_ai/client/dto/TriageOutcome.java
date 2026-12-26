package com.gaspar.desk_help_ai.client.dto;

import com.gaspar.desk_help_ai.domain.LeadTicket;

public record TriageOutcome(LeadTicket ticket, ChatCompletionResult result) {
}
