package ma.upf.helpdesk.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.Priorite;

public record TicketCreateRequest(
        @NotBlank(message = "Le titre est obligatoire")
        @Size(min = 5, max = 100, message = "Le titre doit contenir entre 5 et 100 caracteres")
        String titre,

        @NotBlank(message = "La description est obligatoire")
        @Size(min = 10, max = 2000, message = "La description doit contenir entre 10 et 2000 caracteres")
        String description,

        @NotNull(message = "La priorite est obligatoire")
        Priorite priorite,

        @NotNull(message = "La categorie est obligatoire")
        Categorie categorie,

        @NotBlank(message = "L'email du demandeur est obligatoire")
        @Email(message = "L'email du demandeur est invalide")
        @Size(max = 120)
        String demandeur) {
}
