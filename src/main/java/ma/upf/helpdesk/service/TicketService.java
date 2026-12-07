package ma.upf.helpdesk.service;

import ma.upf.helpdesk.domain.StatutTicket;
import ma.upf.helpdesk.domain.Technicien;
import ma.upf.helpdesk.domain.Ticket;
import ma.upf.helpdesk.domain.TypeAction;
import ma.upf.helpdesk.dto.ChangementStatutRequest;
import ma.upf.helpdesk.dto.PageResponse;
import ma.upf.helpdesk.dto.TechnicienResponse;
import ma.upf.helpdesk.dto.TicketCreateRequest;
import ma.upf.helpdesk.dto.TicketFiltre;
import ma.upf.helpdesk.dto.TicketResponse;
import ma.upf.helpdesk.dto.TicketUpdateRequest;
import ma.upf.helpdesk.exception.BusinessRuleException;
import ma.upf.helpdesk.exception.InvalidRequestException;
import ma.upf.helpdesk.exception.ResourceNotFoundException;
import ma.upf.helpdesk.repository.TechnicienRepository;
import ma.upf.helpdesk.repository.TicketRepository;
import ma.upf.helpdesk.repository.TicketSpecifications;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Regles metier du cycle de vie des tickets :
 * <ul>
 *   <li>R1 - un ticket est cree au statut OUVERT ;</li>
 *   <li>R2 - seules les transitions definies par {@link StatutTicket} sont autorisees ;</li>
 *   <li>R3 - un ticket doit etre assigne avant de passer EN_COURS ;</li>
 *   <li>R4 - passer a RESOLU exige un commentaire de resolution et renseigne la date de resolution ;</li>
 *   <li>R5 - assignation uniquement a un technicien disponible, de la meme specialite que la categorie
 *       du ticket et dont la charge active est inferieure au maximum ;</li>
 *   <li>R6 - un ticket RESOLU ou FERME ne peut plus etre reassigne ; un ticket FERME n'est plus modifiable ;</li>
 *   <li>R7 - un ticket EN_COURS ou EN_ATTENTE ne peut pas etre supprime ;</li>
 *   <li>R8 - chaque evenement est trace dans l'historique.</li>
 * </ul>
 */
@Service
@Transactional
public class TicketService {

    static final String AUTEUR_SYSTEME = "Systeme";

    private final TicketRepository ticketRepository;
    private final TechnicienRepository technicienRepository;
    private final HistoriqueService historiqueService;
    private final CommentaireService commentaireService;
    private final int maxTicketsActifs;

    public TicketService(TicketRepository ticketRepository,
                         TechnicienRepository technicienRepository,
                         HistoriqueService historiqueService,
                         CommentaireService commentaireService,
                         @Value("${helpdesk.max-tickets-actifs:5}") int maxTicketsActifs) {
        this.ticketRepository = ticketRepository;
        this.technicienRepository = technicienRepository;
        this.historiqueService = historiqueService;
        this.commentaireService = commentaireService;
        this.maxTicketsActifs = maxTicketsActifs;
    }

    // R1 + R8
    public TicketResponse creer(TicketCreateRequest request) {
        Ticket ticket = new Ticket(request.titre().trim(), request.description().trim(), request.priorite(),
                request.categorie(), request.demandeur().trim().toLowerCase());
        ticket.setStatut(StatutTicket.OUVERT);
        Ticket enregistre = ticketRepository.save(ticket);
        historiqueService.enregistrer(enregistre, TypeAction.CREATION, null, StatutTicket.OUVERT.name());
        return TicketResponse.from(enregistre);
    }

    @Transactional(readOnly = true)
    public TicketResponse obtenir(Long id) {
        return TicketResponse.from(trouver(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketResponse> rechercher(TicketFiltre filtre, Pageable pageable) {
        return PageResponse.from(ticketRepository
                .findAll(TicketSpecifications.avecFiltre(filtre), pageable)
                .map(TicketResponse::from));
    }

    // R6 + R8
    public TicketResponse modifier(Long id, TicketUpdateRequest request) {
        Ticket ticket = trouver(id);
        if (ticket.getStatut() == StatutTicket.FERME) {
            throw new BusinessRuleException("Un ticket ferme ne peut plus etre modifie");
        }
        Technicien technicien = ticket.getTechnicien();
        if (technicien != null && request.categorie() != technicien.getSpecialite()) {
            throw new BusinessRuleException("La nouvelle categorie " + request.categorie()
                    + " ne correspond pas a la specialite du technicien assigne (" + technicien.getSpecialite()
                    + ")");
        }
        if (request.priorite() != ticket.getPriorite()) {
            historiqueService.enregistrer(ticket, TypeAction.CHANGEMENT_PRIORITE, ticket.getPriorite().name(),
                    request.priorite().name());
            ticket.setPriorite(request.priorite());
        }
        if (request.categorie() != ticket.getCategorie()) {
            historiqueService.enregistrer(ticket, TypeAction.CHANGEMENT_CATEGORIE, ticket.getCategorie().name(),
                    request.categorie().name());
            ticket.setCategorie(request.categorie());
        }
        String titre = request.titre().trim();
        String description = request.description().trim();
        if (!titre.equals(ticket.getTitre()) || !description.equals(ticket.getDescription())) {
            historiqueService.enregistrer(ticket, TypeAction.MODIFICATION, null, "Titre/description");
            ticket.setTitre(titre);
            ticket.setDescription(description);
        }
        return TicketResponse.from(ticket);
    }

    // R2 + R3 + R4 + R8
    public TicketResponse changerStatut(Long id, ChangementStatutRequest request) {
        Ticket ticket = trouver(id);
        StatutTicket actuel = ticket.getStatut();
        StatutTicket cible = request.statut();

        if (!actuel.peutPasserA(cible)) {
            throw new BusinessRuleException("Transition de statut interdite : " + actuel + " -> " + cible);
        }
        if (cible == StatutTicket.EN_COURS && ticket.getTechnicien() == null) {
            throw new BusinessRuleException("Le ticket doit etre assigne a un technicien avant d'etre pris en charge");
        }
        boolean commentaireFourni = request.commentaire() != null && !request.commentaire().isBlank();
        if (cible == StatutTicket.RESOLU && !commentaireFourni) {
            throw new InvalidRequestException("Un commentaire de resolution est obligatoire pour resoudre un ticket");
        }

        ticket.setStatut(cible);
        if (cible == StatutTicket.RESOLU) {
            ticket.setDateResolution(LocalDateTime.now());
        } else if (actuel == StatutTicket.RESOLU && cible == StatutTicket.EN_COURS) {
            // reouverture : le ticket n'est plus resolu
            ticket.setDateResolution(null);
        }
        historiqueService.enregistrer(ticket, TypeAction.CHANGEMENT_STATUT, actuel.name(), cible.name());

        if (commentaireFourni) {
            commentaireService.ajouterSansControle(ticket, auteur(request, ticket), request.commentaire().trim());
        }
        return TicketResponse.from(ticket);
    }

    // R5 + R6 + R8
    public TicketResponse assigner(Long ticketId, Long technicienId) {
        Ticket ticket = trouver(ticketId);
        if (ticket.getStatut() == StatutTicket.RESOLU || ticket.getStatut() == StatutTicket.FERME) {
            throw new BusinessRuleException("Un ticket " + ticket.getStatut() + " ne peut plus etre assigne");
        }
        Technicien technicien = technicienRepository.findById(technicienId)
                .orElseThrow(() -> new ResourceNotFoundException("Technicien", technicienId));
        Technicien precedent = ticket.getTechnicien();
        if (precedent != null && Objects.equals(precedent.getId(), technicien.getId())) {
            throw new BusinessRuleException("Le ticket est deja assigne a ce technicien");
        }
        if (!technicien.isDisponible()) {
            throw new BusinessRuleException("Le technicien " + technicien.getNomComplet() + " n'est pas disponible");
        }
        if (technicien.getSpecialite() != ticket.getCategorie()) {
            throw new BusinessRuleException("La specialite du technicien (" + technicien.getSpecialite()
                    + ") ne correspond pas a la categorie du ticket (" + ticket.getCategorie() + ")");
        }
        long charge = ticketRepository.countByTechnicienIdAndStatutIn(technicien.getId(), StatutTicket.ACTIFS);
        if (charge >= maxTicketsActifs) {
            throw new BusinessRuleException("Le technicien " + technicien.getNomComplet()
                    + " a atteint la charge maximale de " + maxTicketsActifs + " tickets actifs");
        }

        ticket.setTechnicien(technicien);
        historiqueService.enregistrer(ticket, TypeAction.ASSIGNATION,
                precedent == null ? null : precedent.getNomComplet(), technicien.getNomComplet());
        return TicketResponse.from(ticket);
    }

    /** Techniciens a qui le ticket peut etre assigne, du moins charge au plus charge. */
    @Transactional(readOnly = true)
    public List<TechnicienResponse> techniciensEligibles(Long ticketId) {
        Ticket ticket = trouver(ticketId);
        Long actuelId = ticket.getTechnicien() == null ? null : ticket.getTechnicien().getId();
        return technicienRepository.findBySpecialiteAndDisponibleTrue(ticket.getCategorie()).stream()
                .filter(t -> !Objects.equals(t.getId(), actuelId))
                .map(t -> TechnicienResponse.from(t,
                        ticketRepository.countByTechnicienIdAndStatutIn(t.getId(), StatutTicket.ACTIFS)))
                .filter(t -> t.ticketsActifs() < maxTicketsActifs)
                .sorted(Comparator.comparingLong(TechnicienResponse::ticketsActifs)
                        .thenComparing(TechnicienResponse::nom))
                .toList();
    }

    // R7
    public void supprimer(Long id) {
        Ticket ticket = trouver(id);
        if (ticket.getStatut() == StatutTicket.EN_COURS || ticket.getStatut() == StatutTicket.EN_ATTENTE) {
            throw new BusinessRuleException("Un ticket en cours de traitement ne peut pas etre supprime");
        }
        ticketRepository.delete(ticket);
    }

    private Ticket trouver(Long id) {
        return ticketRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
    }

    private static String auteur(ChangementStatutRequest request, Ticket ticket) {
        if (request.auteur() != null && !request.auteur().isBlank()) {
            return request.auteur().trim();
        }
        return ticket.getTechnicien() != null ? ticket.getTechnicien().getNomComplet() : AUTEUR_SYSTEME;
    }
}
