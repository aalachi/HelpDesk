package ma.upf.helpdesk.dto;

import ma.upf.helpdesk.domain.HistoriqueTicket;
import ma.upf.helpdesk.domain.TypeAction;

import java.time.LocalDateTime;

public record HistoriqueResponse(Long id, TypeAction action, String ancienneValeur, String nouvelleValeur,
                                 LocalDateTime date) {

    public static HistoriqueResponse from(HistoriqueTicket h) {
        return new HistoriqueResponse(h.getId(), h.getAction(), h.getAncienneValeur(), h.getNouvelleValeur(),
                h.getDate());
    }
}
