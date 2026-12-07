package ma.upf.helpdesk.repository;

import ma.upf.helpdesk.domain.Ticket;
import ma.upf.helpdesk.dto.TicketFiltre;
import org.springframework.data.jpa.domain.Specification;

/** Construction dynamique des criteres de recherche multicriteres sur les tickets. */
public final class TicketSpecifications {

    private TicketSpecifications() {
    }

    public static Specification<Ticket> avecFiltre(TicketFiltre filtre) {
        Specification<Ticket> spec = (root, query, cb) -> cb.conjunction();
        if (filtre == null) {
            return spec;
        }
        if (filtre.statut() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("statut"), filtre.statut()));
        }
        if (filtre.priorite() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("priorite"), filtre.priorite()));
        }
        if (filtre.categorie() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("categorie"), filtre.categorie()));
        }
        if (filtre.technicienId() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("technicien").get("id"), filtre.technicienId()));
        }
        if (Boolean.TRUE.equals(filtre.nonAssigne())) {
            spec = spec.and((root, query, cb) -> cb.isNull(root.get("technicien")));
        }
        if (filtre.recherche() != null && !filtre.recherche().isBlank()) {
            String motif = "%" + filtre.recherche().trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("titre")), motif),
                    cb.like(cb.lower(root.get("description")), motif),
                    cb.like(cb.lower(root.get("demandeur")), motif)));
        }
        return spec;
    }
}
