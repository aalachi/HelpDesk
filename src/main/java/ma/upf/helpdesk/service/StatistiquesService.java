package ma.upf.helpdesk.service;

import ma.upf.helpdesk.domain.Priorite;
import ma.upf.helpdesk.domain.StatutTicket;
import ma.upf.helpdesk.dto.StatistiquesResponse;
import ma.upf.helpdesk.repository.TechnicienRepository;
import ma.upf.helpdesk.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class StatistiquesService {

    private final TicketRepository ticketRepository;
    private final TechnicienRepository technicienRepository;

    public StatistiquesService(TicketRepository ticketRepository, TechnicienRepository technicienRepository) {
        this.ticketRepository = ticketRepository;
        this.technicienRepository = technicienRepository;
    }

    public StatistiquesResponse calculer() {
        Map<StatutTicket, Long> parStatut = new EnumMap<>(StatutTicket.class);
        for (StatutTicket s : StatutTicket.values()) {
            parStatut.put(s, 0L);
        }
        for (Object[] ligne : ticketRepository.compterParStatut()) {
            parStatut.put((StatutTicket) ligne[0], (Long) ligne[1]);
        }

        Map<Priorite, Long> parPriorite = new EnumMap<>(Priorite.class);
        for (Priorite p : Priorite.values()) {
            parPriorite.put(p, 0L);
        }
        for (Object[] ligne : ticketRepository.compterParPriorite()) {
            parPriorite.put((Priorite) ligne[0], (Long) ligne[1]);
        }

        long total = parStatut.values().stream().mapToLong(Long::longValue).sum();
        long nonAssignes = ticketRepository.countByTechnicienIsNullAndStatutIn(StatutTicket.ACTIFS);
        long disponibles = technicienRepository.countByDisponibleTrue();
        return new StatistiquesResponse(total, parStatut, parPriorite, nonAssignes, disponibles);
    }
}
