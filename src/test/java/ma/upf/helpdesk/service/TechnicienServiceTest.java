package ma.upf.helpdesk.service;

import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.StatutTicket;
import ma.upf.helpdesk.domain.Technicien;
import ma.upf.helpdesk.domain.Ticket;
import ma.upf.helpdesk.dto.TechnicienRequest;
import ma.upf.helpdesk.dto.TechnicienResponse;
import ma.upf.helpdesk.exception.BusinessRuleException;
import ma.upf.helpdesk.exception.DuplicateResourceException;
import ma.upf.helpdesk.exception.ResourceNotFoundException;
import ma.upf.helpdesk.repository.TechnicienRepository;
import ma.upf.helpdesk.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TechnicienServiceTest {

    @Mock
    private TechnicienRepository technicienRepository;
    @Mock
    private TicketRepository ticketRepository;

    private TechnicienService service;

    @BeforeEach
    void setUp() {
        service = new TechnicienService(technicienRepository, ticketRepository);
    }

    private static TechnicienRequest requete(String email, Categorie specialite, Boolean disponible) {
        return new TechnicienRequest(" Benali ", " Youssef ", email, " ", specialite, disponible);
    }

    private static Technicien technicien(Long id, Categorie specialite) {
        Technicien t = new Technicien("Benali", "Youssef", "y.benali@helpdesk.local", specialite);
        t.setId(id);
        return t;
    }

    @Test
    @DisplayName("Creation : email normalise, disponible par defaut, telephone vide ignore")
    void creationNominale() {
        when(technicienRepository.existsByEmailIgnoreCase("y.benali@helpdesk.local")).thenReturn(false);
        when(technicienRepository.save(any(Technicien.class))).thenAnswer(inv -> {
            Technicien t = inv.getArgument(0);
            t.setId(1L);
            return t;
        });

        TechnicienResponse r = service.creer(requete(" Y.Benali@HelpDesk.local ", Categorie.RESEAU, null));

        assertThat(r.email()).isEqualTo("y.benali@helpdesk.local");
        assertThat(r.nom()).isEqualTo("Benali");
        assertThat(r.telephone()).isNull();
        assertThat(r.disponible()).isTrue();
        assertThat(r.ticketsActifs()).isZero();
    }

    @Test
    @DisplayName("Creation : email deja utilise -> 409")
    void creationEmailDuplique() {
        when(technicienRepository.existsByEmailIgnoreCase("y.benali@helpdesk.local")).thenReturn(true);

        assertThatThrownBy(() -> service.creer(requete("y.benali@helpdesk.local", Categorie.RESEAU, true)))
                .isInstanceOf(DuplicateResourceException.class);
        verify(technicienRepository, never()).save(any());
    }

    @Test
    @DisplayName("Modification : email deja pris par un autre technicien -> 409")
    void modificationEmailDuplique() {
        when(technicienRepository.findById(1L)).thenReturn(Optional.of(technicien(1L, Categorie.RESEAU)));
        when(technicienRepository.existsByEmailIgnoreCaseAndIdNot("autre@helpdesk.local", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.modifier(1L, requete("autre@helpdesk.local", Categorie.RESEAU, true)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    @DisplayName("Modification : changer la specialite avec des tickets actifs -> 409")
    void modificationSpecialiteAvecTicketsActifs() {
        when(technicienRepository.findById(1L)).thenReturn(Optional.of(technicien(1L, Categorie.RESEAU)));
        when(ticketRepository.countByTechnicienIdAndStatutIn(1L, StatutTicket.ACTIFS)).thenReturn(2L);

        assertThatThrownBy(() -> service.modifier(1L, requete("y.benali@helpdesk.local", Categorie.LOGICIEL, true)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Modification nominale")
    void modificationNominale() {
        Technicien t = technicien(1L, Categorie.RESEAU);
        when(technicienRepository.findById(1L)).thenReturn(Optional.of(t));
        when(ticketRepository.countByTechnicienIdAndStatutIn(1L, StatutTicket.ACTIFS)).thenReturn(0L);

        TechnicienResponse r = service.modifier(1L,
                new TechnicienRequest("Benali", "Youssef", "y.benali@helpdesk.local", "0612345678",
                        Categorie.SECURITE, false));

        assertThat(r.specialite()).isEqualTo(Categorie.SECURITE);
        assertThat(r.telephone()).isEqualTo("0612345678");
        assertThat(r.disponible()).isFalse();
    }

    @Test
    void changerDisponibilite() {
        Technicien t = technicien(1L, Categorie.RESEAU);
        when(technicienRepository.findById(1L)).thenReturn(Optional.of(t));

        assertThat(service.changerDisponibilite(1L, false).disponible()).isFalse();
    }

    @Test
    void obtenirInexistantLeve404() {
        when(technicienRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtenir(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void obtenirRetourneLaCharge() {
        when(technicienRepository.findById(1L)).thenReturn(Optional.of(technicien(1L, Categorie.RESEAU)));
        when(ticketRepository.countByTechnicienIdAndStatutIn(1L, StatutTicket.ACTIFS)).thenReturn(4L);

        assertThat(service.obtenir(1L).ticketsActifs()).isEqualTo(4L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listerAvecFiltres() {
        when(technicienRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(technicien(1L, Categorie.RESEAU)));

        assertThat(service.lister(Categorie.RESEAU, true)).hasSize(1);
    }

    @Test
    @DisplayName("Suppression : technicien avec tickets actifs -> 409")
    void suppressionAvecTicketsActifs() {
        when(technicienRepository.findById(1L)).thenReturn(Optional.of(technicien(1L, Categorie.RESEAU)));
        when(ticketRepository.countByTechnicienIdAndStatutIn(1L, StatutTicket.ACTIFS)).thenReturn(1L);

        assertThatThrownBy(() -> service.supprimer(1L)).isInstanceOf(BusinessRuleException.class);
        verify(technicienRepository, never()).delete(any(Technicien.class));
    }

    @Test
    @DisplayName("Suppression : les tickets termines sont detaches du technicien")
    void suppressionDetacheLesTicketsTermines() {
        Technicien t = technicien(1L, Categorie.RESEAU);
        Ticket termine = new Ticket();
        termine.setTechnicien(t);
        t.getTickets().add(termine);
        when(technicienRepository.findById(1L)).thenReturn(Optional.of(t));
        when(ticketRepository.countByTechnicienIdAndStatutIn(1L, StatutTicket.ACTIFS)).thenReturn(0L);

        service.supprimer(1L);

        assertThat(termine.getTechnicien()).isNull();
        ArgumentCaptor<Technicien> captor = ArgumentCaptor.forClass(Technicien.class);
        verify(technicienRepository).delete(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(1L);
    }
}
