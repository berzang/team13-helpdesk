package edu.team13.helpdesk.ticket.domain;

import java.time.Duration;

public enum Priority {
    LOW(Duration.ofHours(72)),
    MEDIUM(Duration.ofHours(24)),
    HIGH(Duration.ofHours(4));

    private final Duration responseTime;

    Priority(Duration responseTime) {
        this.responseTime = responseTime;
    }

    public Duration getResponseTime() {
        return responseTime;
    }
}
