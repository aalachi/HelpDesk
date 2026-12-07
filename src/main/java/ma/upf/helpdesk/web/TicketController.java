package ma.upf.helpdesk.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.Priorite;
import ma.upf.helpdesk.domain.StatutTicket;
import ma.upf.helpdesk.dto.AssignationRequest;
import ma.upf.helpdesk.dto.ChangementStatutRequest;
import ma.upf.helpdesk.dto.CommentaireRequest;
import ma.upf.helpdesk.dto.CommentaireResponse;
import ma.upf.helpdesk.dto.HistoriqueResponse;
import ma.upf.helpdesk.dto.PageResponse;
import ma.upf.helpdesk.dto.TechnicienResponse;
import ma.upf.helpdesk.dto.TicketCreateRequest;
import ma.upf.helpdesk.dto.TicketFiltre;
import ma.upf.helpdesk.dto.TicketResponse;
import ma.upf.helpdesk.dto.TicketUpdateRequest;
import ma.upf.helpdesk.service.CommentaireService;
import ma.upf.helpdesk.service.HistoriqueService;
import ma.upf.helpdesk.service.TicketService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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
@RequestMapping("/api/tickets")
@Tag(name = "Tickets", description = "Gestion des tickets d'incident")
public class TicketController {

    private final TicketService ticketService;
    private final CommentaireService commentaireService;
    private final HistoriqueService historiqueService;

    public TicketController(TicketService ticketService, CommentaireService commentaireService,
                            HistoriqueService historiqueService) {
        this.ticketService = ticketService;
        this.commentaireService = commentaireService;
        this.historiqueService = historiqueService;
    }

    @GetMapping
    @Operation(summary = "Rechercher les tickets (filtres multicriteres + pagination)")
    public PageResponse<TicketResponse> rechercher(
            @RequestParam(required = false) StatutTicket statut,
            @RequestParam(required = false) Priorite priorite,
            @RequestParam(required = false) Categorie categorie,
            @RequestParam(required = false) Long technicienId,
            @RequestParam(required = false) Boolean nonAssigne,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 10, sort = "dateCreation", direction = Sort.Direction.DESC) Pageable pageable) {
        return ticketService.rechercher(
                new TicketFiltre(statut, priorite, categorie, technicienId, nonAssigne, q), pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un ticket")
    public TicketResponse obtenir(@PathVariable Long id) {
        return ticketService.obtenir(id);
    }

    @PostMapping
    @Operation(summary = "Creer un ticket (statut initial OUVERT)")
    public ResponseEntity<TicketResponse> creer(@Valid @RequestBody TicketCreateRequest request) {
        TicketResponse cree = ticketService.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier le titre, la description, la priorite ou la categorie")
    public TicketResponse modifier(@PathVariable Long id, @Valid @RequestBody TicketUpdateRequest request) {
        return ticketService.modifier(id, request);
    }

    @PatchMapping("/{id}/statut")
    @Operation(summary = "Changer le statut d'un ticket")
    public TicketResponse changerStatut(@PathVariable Long id,
                                        @Valid @RequestBody ChangementStatutRequest request) {
        return ticketService.changerStatut(id, request);
    }

    @PatchMapping("/{id}/assignation")
    @Operation(summary = "Assigner le ticket a un technicien")
    public TicketResponse assigner(@PathVariable Long id, @Valid @RequestBody AssignationRequest request) {
        return ticketService.assigner(id, request.technicienId());
    }

    @GetMapping("/{id}/techniciens-eligibles")
    @Operation(summary = "Lister les techniciens a qui le ticket peut etre assigne")
    public List<TechnicienResponse> techniciensEligibles(@PathVariable Long id) {
        return ticketService.techniciensEligibles(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un ticket")
    public void supprimer(@PathVariable Long id) {
        ticketService.supprimer(id);
    }

    @GetMapping("/{id}/commentaires")
    @Operation(summary = "Lister les commentaires d'un ticket")
    public List<CommentaireResponse> commentaires(@PathVariable Long id) {
        return commentaireService.lister(id);
    }

    @PostMapping("/{id}/commentaires")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un commentaire")
    public CommentaireResponse ajouterCommentaire(@PathVariable Long id,
                                                  @Valid @RequestBody CommentaireRequest request) {
        return commentaireService.ajouter(id, request);
    }

    @GetMapping("/{id}/historique")
    @Operation(summary = "Consulter l'historique complet d'un ticket")
    public List<HistoriqueResponse> historique(@PathVariable Long id) {
        return historiqueService.lister(id);
    }
}
