package ma.upf.helpdesk.dto;

import ma.upf.helpdesk.domain.Commentaire;

import java.time.LocalDateTime;

public record CommentaireResponse(Long id, String auteur, String contenu, LocalDateTime dateCreation) {

    public static CommentaireResponse from(Commentaire c) {
        return new CommentaireResponse(c.getId(), c.getAuteur(), c.getContenu(), c.getDateCreation());
    }
}
