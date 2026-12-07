package ma.upf.helpdesk.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import ma.upf.helpdesk.dto.StatistiquesResponse;
import ma.upf.helpdesk.service.StatistiquesService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/statistiques")
@Tag(name = "Statistiques", description = "Indicateurs du tableau de bord")
public class StatistiquesController {

    private final StatistiquesService statistiquesService;

    public StatistiquesController(StatistiquesService statistiquesService) {
        this.statistiquesService = statistiquesService;
    }

    @GetMapping
    @Operation(summary = "Indicateurs globaux (par statut, par priorite, non assignes)")
    public StatistiquesResponse statistiques() {
        return statistiquesService.calculer();
    }
}
