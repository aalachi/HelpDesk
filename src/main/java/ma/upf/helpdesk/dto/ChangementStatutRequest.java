package ma.upf.helpdesk.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.upf.helpdesk.domain.StatutTicket;

/**
 * Demande de changement de statut. Le commentaire est obligatoire pour passer a RESOLU
 * (il decrit la resolution apportee).
 */
public record ChangementStatutRequest(
        @NotNull(message = "Le nouveau statut est obligatoire")
        StatutTicket statut,

        @Size(max = 1000, message = "Le commentaire ne doit pas depasser 1000 caracteres")
        String commentaire,

        @Size(max = 100)
        String auteur) {
}
