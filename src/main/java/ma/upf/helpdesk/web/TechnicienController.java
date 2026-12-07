package ma.upf.helpdesk.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.dto.DisponibiliteRequest;
import ma.upf.helpdesk.dto.TechnicienRequest;
import ma.upf.helpdesk.dto.TechnicienResponse;
import ma.upf.helpdesk.service.TechnicienService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/techniciens")
@Tag(name = "Techniciens", description = "Gestion des techniciens du support")
public class TechnicienController {

    private final TechnicienService technicienService;

    public TechnicienController(TechnicienService technicienService) {
        this.technicienService = technicienService;
    }

    @GetMapping
    @Operation(summary = "Lister les techniciens (filtre par specialite et disponibilite)")
    public List<TechnicienResponse> lister(@RequestParam(required = false) Categorie specialite,
                                           @RequestParam(required = false) Boolean disponible) {
        return technicienService.lister(specialite, disponible);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un technicien")
    public TechnicienResponse obtenir(@PathVariable Long id) {
        return technicienService.obtenir(id);
    }

    @PostMapping
    @Operation(summary = "Creer un technicien")
    public ResponseEntity<TechnicienResponse> creer(@Valid @RequestBody TechnicienRequest request) {
        TechnicienResponse cree = technicienService.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un technicien")
    public TechnicienResponse modifier(@PathVariable Long id, @Valid @RequestBody TechnicienRequest request) {
        return technicienService.modifier(id, request);
    }

    @PatchMapping("/{id}/disponibilite")
    @Operation(summary = "Changer la disponibilite d'un technicien")
    public TechnicienResponse changerDisponibilite(@PathVariable Long id,
                                                   @Valid @RequestBody DisponibiliteRequest request) {
        return technicienService.changerDisponibilite(id, request.disponible());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un technicien")
    public void supprimer(@PathVariable Long id) {
        technicienService.supprimer(id);
    }
}
