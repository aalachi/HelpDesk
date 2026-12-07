package ma.upf.helpdesk.dto;

import jakarta.validation.constraints.NotNull;

public record AssignationRequest(
        @NotNull(message = "L'identifiant du technicien est obligatoire")
        Long technicienId) {
}
