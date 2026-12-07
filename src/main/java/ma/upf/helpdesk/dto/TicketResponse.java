package ma.upf.helpdesk.dto;

import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.Priorite;
import ma.upf.helpdesk.domain.StatutTicket;
import ma.upf.helpdesk.domain.Ticket;

import java.time.LocalDateTime;
import java.util.List;

public record TicketResponse(
        Long id,
        String titre,
        String description,
        Priorite priorite,
        StatutTicket statut,
        Categorie categorie,
        String demandeur,
        TechnicienResume technicien,
        List<StatutTicket> transitionsPossibles,
        LocalDateTime dateCreation,
        LocalDateTime dateMiseAJour,
        LocalDateTime dateResolution) {

    public static TicketResponse from(Ticket t) {
        return new TicketResponse(t.getId(), t.getTitre(), t.getDescription(), t.getPriorite(),
                t.getStatut(), t.getCategorie(), t.getDemandeur(), TechnicienResume.from(t.getTechnicien()),
                t.getStatut().transitionsPossibles(), t.getDateCreation(), t.getDateMiseAJour(),
                t.getDateResolution());
    }
}
