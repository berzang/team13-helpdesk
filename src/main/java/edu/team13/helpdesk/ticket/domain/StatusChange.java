package edu.team13.helpdesk.ticket.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;

@Embeddable
public record StatusChange(
        @Enumerated(EnumType.STRING) @Column(name = "from_status") TicketStatus from,
        @Enumerated(EnumType.STRING) @Column(name = "to_status") TicketStatus to,
        long actorId,
        @Column(name = "changed_at") Instant at,
        @Column(length = 1000) String note) {

    static final String REASON_SEPARATOR = ". Reason: ";

    StatusChange withoutReason() {
        if (to != TicketStatus.ASSIGNED || note == null || !note.contains(REASON_SEPARATOR)) {
            return this;
        }
        return new StatusChange(from, to, actorId, at, note.substring(0, note.indexOf(REASON_SEPARATOR)));
    }
}
