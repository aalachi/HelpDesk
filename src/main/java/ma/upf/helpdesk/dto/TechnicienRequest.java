package ma.upf.helpdesk.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ma.upf.helpdesk.domain.Categorie;

public record TechnicienRequest(
        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 50)
        String nom,

        @NotBlank(message = "Le prenom est obligatoire")
        @Size(max = 50)
        String prenom,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "L'email est invalide")
        @Size(max = 120)
        String email,

        @Pattern(regexp = "^$|^\\+?[0-9 ]{8,20}$", message = "Le telephone est invalide")
        String telephone,

        @NotNull(message = "La specialite est obligatoire")
        Categorie specialite,

        Boolean disponible) {
}
