package ma.upf.helpdesk.service;

import ma.upf.helpdesk.domain.Commentaire;
import ma.upf.helpdesk.domain.StatutTicket;
import ma.upf.helpdesk.domain.Ticket;
import ma.upf.helpdesk.domain.TypeAction;
import ma.upf.helpdesk.dto.CommentaireRequest;
import ma.upf.helpdesk.dto.CommentaireResponse;
import ma.upf.helpdesk.exception.BusinessRuleException;
import ma.upf.helpdesk.exception.ResourceNotFoundException;
import ma.upf.helpdesk.repository.CommentaireRepository;
import ma.upf.helpdesk.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CommentaireService {

    private final CommentaireRepository commentaireRepository;
    private final TicketRepository ticketRepository;
    private final HistoriqueService historiqueService;

    public CommentaireService(CommentaireRepository commentaireRepository, TicketRepository ticketRepository,
                              HistoriqueService historiqueService) {
        this.commentaireRepository = commentaireRepository;
        this.ticketRepository = ticketRepository;
        this.historiqueService = historiqueService;
    }

    /** Regle : on ne peut plus commenter un ticket FERME. */
    public CommentaireResponse ajouter(Long ticketId, CommentaireRequest request) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        if (ticket.getStatut() == StatutTicket.FERME) {
            throw new BusinessRuleException("Impossible de commenter un ticket ferme");
        }
        Commentaire commentaire = ajouterSansControle(ticket, request.auteur().trim(), request.contenu().trim());
        historiqueService.enregistrer(ticket, TypeAction.COMMENTAIRE, null, request.auteur().trim());
        return CommentaireResponse.from(commentaire);
    }

    Commentaire ajouterSansControle(Ticket ticket, String auteur, String contenu) {
        Commentaire commentaire = new Commentaire(ticket, auteur, contenu);
        ticket.getCommentaires().add(commentaire);
        return commentaireRepository.save(commentaire);
    }

    @Transactional(readOnly = true)
    public List<CommentaireResponse> lister(Long ticketId) {
        if (!ticketRepository.existsById(ticketId)) {
            throw new ResourceNotFoundException("Ticket", ticketId);
        }
        return commentaireRepository.findByTicketIdOrderByDateCreationAsc(ticketId).stream()
                .map(CommentaireResponse::from)
                .toList();
    }
}
