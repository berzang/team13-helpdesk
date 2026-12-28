package edu.team13.helpdesk.ticket.domain;

import java.time.Duration;
import java.util.Optional;

public enum Priority {
    LOW(Duration.ofHours(72), null),
    MEDIUM(Duration.ofHours(24), Duration.ofHours(48)),
    HIGH(Duration.ofHours(4), Duration.ofHours(4));

    private final Duration responseTime;
    private final Duration escalationTime;

    Priority(Duration responseTime, Duration escalationTime) {
        this.responseTime = responseTime;
        this.escalationTime = escalationTime;
    }

    public Duration getResponseTime() {
        return responseTime;
    }

    public Optional<Duration> getEscalationTime() {
        return Optional.ofNullable(escalationTime);
    }
}
