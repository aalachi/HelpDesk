package ma.upf.helpdesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentaireRequest(
        @NotBlank(message = "L'auteur est obligatoire")
        @Size(max = 100)
        String auteur,

        @NotBlank(message = "Le contenu est obligatoire")
        @Size(max = 1000, message = "Le commentaire ne doit pas depasser 1000 caracteres")
        String contenu) {
}
