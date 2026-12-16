package com.gaspar.desk_help_ai.domain;

public record LeadTicket(
        String name,
        String email,
        String phone,
        String serviceInterested,
        boolean requireHuman,
        String summary
) {
}
