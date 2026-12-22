package edu.team13.helpdesk.ticket.persistence;

import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.ticket.domain.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    long countByTechnicianIdAndStatusIn(Long technicianId, Collection<TicketStatus> statuses);

    List<Ticket> findAllByOrderByCreatedAtDesc();
}
