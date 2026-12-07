package ma.upf.helpdesk.dto;

import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.Technicien;

public record TechnicienResponse(
        Long id,
        String nom,
        String prenom,
        String email,
        String telephone,
        Categorie specialite,
        boolean disponible,
        long ticketsActifs) {

    public static TechnicienResponse from(Technicien t, long ticketsActifs) {
        return new TechnicienResponse(t.getId(), t.getNom(), t.getPrenom(), t.getEmail(),
                t.getTelephone(), t.getSpecialite(), t.isDisponible(), ticketsActifs);
    }
}
