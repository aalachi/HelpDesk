package ma.upf.helpdesk.dto;

import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.Technicien;

public record TechnicienResume(Long id, String nomComplet, Categorie specialite) {

    public static TechnicienResume from(Technicien t) {
        return t == null ? null : new TechnicienResume(t.getId(), t.getNomComplet(), t.getSpecialite());
    }
}
