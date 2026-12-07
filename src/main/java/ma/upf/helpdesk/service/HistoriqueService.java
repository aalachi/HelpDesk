package ma.upf.helpdesk.service;

import ma.upf.helpdesk.domain.HistoriqueTicket;
import ma.upf.helpdesk.domain.Ticket;
import ma.upf.helpdesk.domain.TypeAction;
import ma.upf.helpdesk.dto.HistoriqueResponse;
import ma.upf.helpdesk.exception.ResourceNotFoundException;
import ma.upf.helpdesk.repository.HistoriqueTicketRepository;
import ma.upf.helpdesk.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class HistoriqueService {

    private final HistoriqueTicketRepository historiqueRepository;
    private final TicketRepository ticketRepository;

    public HistoriqueService(HistoriqueTicketRepository historiqueRepository, TicketRepository ticketRepository) {
        this.historiqueRepository = historiqueRepository;
        this.ticketRepository = ticketRepository;
    }

    public HistoriqueTicket enregistrer(Ticket ticket, TypeAction action, String ancienne, String nouvelle) {
        HistoriqueTicket entree = new HistoriqueTicket(ticket, action, ancienne, nouvelle);
        ticket.getHistorique().add(entree);
        return historiqueRepository.save(entree);
    }

    @Transactional(readOnly = true)
    public List<HistoriqueResponse> lister(Long ticketId) {
        if (!ticketRepository.existsById(ticketId)) {
            throw new ResourceNotFoundException("Ticket", ticketId);
        }
        return historiqueRepository.findByTicketIdOrderByDateAscIdAsc(ticketId).stream()
                .map(HistoriqueResponse::from)
                .toList();
    }
}
