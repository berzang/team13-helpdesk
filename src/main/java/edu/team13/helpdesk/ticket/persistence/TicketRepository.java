package edu.team13.helpdesk.ticket.persistence;

import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.ticket.domain.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    long countByTechnicianIdAndStatusIn(Long technicianId, Collection<TicketStatus> statuses);

    Page<Ticket> findByRequesterId(Long requesterId, Pageable pageable);
}
