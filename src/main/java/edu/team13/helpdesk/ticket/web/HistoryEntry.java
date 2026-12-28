package edu.team13.helpdesk.ticket.web;

import edu.team13.helpdesk.ticket.domain.StatusChange;
import edu.team13.helpdesk.ticket.domain.TicketStatus;

import java.time.Instant;
import java.util.Map;

public record HistoryEntry(TicketStatus from, TicketStatus to, long actorId, String actorName, Instant at,
                           String note) {

    public static HistoryEntry from(StatusChange change, Map<Long, String> names) {
        return new HistoryEntry(change.from(), change.to(), change.actorId(), names.get(change.actorId()),
                change.at(), change.note());
    }
}
