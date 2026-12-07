package ma.upf.helpdesk.dto;

import ma.upf.helpdesk.domain.Priorite;
import ma.upf.helpdesk.domain.StatutTicket;

import java.util.Map;

public record StatistiquesResponse(
        long total,
        Map<StatutTicket, Long> parStatut,
        Map<Priorite, Long> parPriorite,
        long actifsNonAssignes,
        long techniciensDisponibles) {
}
