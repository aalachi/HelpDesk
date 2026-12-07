package ma.upf.helpdesk.repository;

import ma.upf.helpdesk.domain.StatutTicket;
import ma.upf.helpdesk.domain.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    long countByTechnicienIdAndStatutIn(Long technicienId, Collection<StatutTicket> statuts);

    long countByTechnicienIsNullAndStatutIn(Collection<StatutTicket> statuts);

    @Query("select t.statut, count(t) from Ticket t group by t.statut")
    List<Object[]> compterParStatut();

    @Query("select t.priorite, count(t) from Ticket t group by t.priorite")
    List<Object[]> compterParPriorite();
}
