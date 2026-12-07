package ma.upf.helpdesk.dto;

import jakarta.validation.constraints.NotNull;

public record DisponibiliteRequest(
        @NotNull(message = "La disponibilite est obligatoire")
        Boolean disponible) {
}
