package ma.upf.helpdesk.repository;

import ma.upf.helpdesk.domain.HistoriqueTicket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoriqueTicketRepository extends JpaRepository<HistoriqueTicket, Long> {

    List<HistoriqueTicket> findByTicketIdOrderByDateAscIdAsc(Long ticketId);
}
