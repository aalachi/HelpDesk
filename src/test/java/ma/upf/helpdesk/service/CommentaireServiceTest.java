package ma.upf.helpdesk.service;

import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.Commentaire;
import ma.upf.helpdesk.domain.Priorite;
import ma.upf.helpdesk.domain.StatutTicket;
import ma.upf.helpdesk.domain.Ticket;
import ma.upf.helpdesk.domain.TypeAction;
import ma.upf.helpdesk.dto.CommentaireRequest;
import ma.upf.helpdesk.dto.CommentaireResponse;
import ma.upf.helpdesk.exception.BusinessRuleException;
import ma.upf.helpdesk.exception.ResourceNotFoundException;
import ma.upf.helpdesk.repository.CommentaireRepository;
import ma.upf.helpdesk.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentaireServiceTest {

    @Mock
    private CommentaireRepository commentaireRepository;
    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private HistoriqueService historiqueService;

    private CommentaireService service;

    @BeforeEach
    void setUp() {
        service = new CommentaireService(commentaireRepository, ticketRepository, historiqueService);
    }

    private static Ticket ticket(StatutTicket statut) {
        Ticket t = new Ticket("Panne reseau", "Plus de reseau", Priorite.HAUTE, Categorie.RESEAU, "u@upf.ac.ma");
        t.setId(1L);
        t.setStatut(statut);
        return t;
    }

    @Test
    @DisplayName("Ajout d'un commentaire : rattache au ticket et trace dans l'historique")
    void ajoutNominal() {
        Ticket t = ticket(StatutTicket.EN_COURS);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(t));
        when(commentaireRepository.save(any(Commentaire.class))).thenAnswer(inv -> inv.getArgument(0));

        CommentaireResponse r = service.ajouter(1L, new CommentaireRequest(" Karim ", " Piece commandee "));

        assertThat(r.auteur()).isEqualTo("Karim");
        assertThat(r.contenu()).isEqualTo("Piece commandee");
        assertThat(t.getCommentaires()).hasSize(1);
        verify(historiqueService).enregistrer(t, TypeAction.COMMENTAIRE, null, "Karim");
    }

    @Test
    @DisplayName("Impossible de commenter un ticket FERME (409)")
    void ticketFerme() {
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket(StatutTicket.FERME)));

        assertThatThrownBy(() -> service.ajouter(1L, new CommentaireRequest("Karim", "Trop tard")))
                .isInstanceOf(BusinessRuleException.class);
        verify(commentaireRepository, never()).save(any());
    }

    @Test
    void ticketInexistant() {
        when(ticketRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.ajouter(1L, new CommentaireRequest("Karim", "Hello")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listerCommentaires() {
        Ticket t = ticket(StatutTicket.OUVERT);
        when(ticketRepository.existsById(1L)).thenReturn(true);
        when(commentaireRepository.findByTicketIdOrderByDateCreationAsc(1L))
                .thenReturn(List.of(new Commentaire(t, "A", "premier"), new Commentaire(t, "B", "second")));

        assertThat(service.lister(1L)).extracting(CommentaireResponse::contenu).containsExactly("premier", "second");
    }

    @Test
    void listerSurTicketInexistant() {
        when(ticketRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> service.lister(1L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
