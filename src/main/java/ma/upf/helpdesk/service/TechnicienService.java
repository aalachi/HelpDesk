package ma.upf.helpdesk.service;

import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.StatutTicket;
import ma.upf.helpdesk.domain.Technicien;
import ma.upf.helpdesk.dto.TechnicienRequest;
import ma.upf.helpdesk.dto.TechnicienResponse;
import ma.upf.helpdesk.exception.BusinessRuleException;
import ma.upf.helpdesk.exception.DuplicateResourceException;
import ma.upf.helpdesk.exception.ResourceNotFoundException;
import ma.upf.helpdesk.repository.TechnicienRepository;
import ma.upf.helpdesk.repository.TicketRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TechnicienService {

    private final TechnicienRepository technicienRepository;
    private final TicketRepository ticketRepository;

    public TechnicienService(TechnicienRepository technicienRepository, TicketRepository ticketRepository) {
        this.technicienRepository = technicienRepository;
        this.ticketRepository = ticketRepository;
    }

    /** Regle : l'email d'un technicien est unique. */
    public TechnicienResponse creer(TechnicienRequest request) {
        String email = normaliserEmail(request.email());
        if (technicienRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Un technicien avec l'email " + email + " existe deja");
        }
        Technicien technicien = new Technicien();
        appliquer(technicien, request, email);
        technicien.setDisponible(request.disponible() == null || request.disponible());
        return toResponse(technicienRepository.save(technicien));
    }

    public TechnicienResponse modifier(Long id, TechnicienRequest request) {
        Technicien technicien = trouver(id);
        String email = normaliserEmail(request.email());
        if (technicienRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new DuplicateResourceException("Un technicien avec l'email " + email + " existe deja");
        }
        if (request.specialite() != technicien.getSpecialite() && chargeActive(id) > 0) {
            throw new BusinessRuleException(
                    "Impossible de changer la specialite d'un technicien qui a des tickets actifs");
        }
        appliquer(technicien, request, email);
        if (request.disponible() != null) {
            technicien.setDisponible(request.disponible());
        }
        return toResponse(technicien);
    }

    public TechnicienResponse changerDisponibilite(Long id, boolean disponible) {
        Technicien technicien = trouver(id);
        technicien.setDisponible(disponible);
        return toResponse(technicien);
    }

    @Transactional(readOnly = true)
    public TechnicienResponse obtenir(Long id) {
        return toResponse(trouver(id));
    }

    @Transactional(readOnly = true)
    public List<TechnicienResponse> lister(Categorie specialite, Boolean disponible) {
        Specification<Technicien> spec = (root, query, cb) -> cb.conjunction();
        if (specialite != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("specialite"), specialite));
        }
        if (disponible != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("disponible"), disponible));
        }
        return technicienRepository.findAll(spec, Sort.by("nom", "prenom")).stream()
                .map(this::toResponse)
                .toList();
    }

    /** Regle : un technicien ayant des tickets actifs ne peut pas etre supprime. */
    public void supprimer(Long id) {
        Technicien technicien = trouver(id);
        if (chargeActive(id) > 0) {
            throw new BusinessRuleException("Impossible de supprimer un technicien qui a des tickets actifs");
        }
        technicien.getTickets().forEach(t -> t.setTechnicien(null));
        technicienRepository.delete(technicien);
    }

    long chargeActive(Long technicienId) {
        return ticketRepository.countByTechnicienIdAndStatutIn(technicienId, StatutTicket.ACTIFS);
    }

    private Technicien trouver(Long id) {
        return technicienRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Technicien", id));
    }

    private TechnicienResponse toResponse(Technicien t) {
        return TechnicienResponse.from(t, t.getId() == null ? 0 : chargeActive(t.getId()));
    }

    private static void appliquer(Technicien t, TechnicienRequest r, String email) {
        t.setNom(r.nom().trim());
        t.setPrenom(r.prenom().trim());
        t.setEmail(email);
        t.setTelephone(r.telephone() == null || r.telephone().isBlank() ? null : r.telephone().trim());
        t.setSpecialite(r.specialite());
    }

    private static String normaliserEmail(String email) {
        return email.trim().toLowerCase();
    }
}
