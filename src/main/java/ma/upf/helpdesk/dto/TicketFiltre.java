package ma.upf.helpdesk.dto;

import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.Priorite;
import ma.upf.helpdesk.domain.StatutTicket;

public record TicketFiltre(
        StatutTicket statut,
        Priorite priorite,
        Categorie categorie,
        Long technicienId,
        Boolean nonAssigne,
        String recherche) {
}
