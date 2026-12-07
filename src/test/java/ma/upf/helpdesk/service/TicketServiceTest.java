package ma.upf.helpdesk.service;

import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.Priorite;
import ma.upf.helpdesk.domain.StatutTicket;
import ma.upf.helpdesk.domain.Technicien;
import ma.upf.helpdesk.domain.Ticket;
import ma.upf.helpdesk.domain.TypeAction;
import ma.upf.helpdesk.dto.ChangementStatutRequest;
import ma.upf.helpdesk.dto.PageResponse;
import ma.upf.helpdesk.dto.TechnicienResponse;
import ma.upf.helpdesk.dto.TicketCreateRequest;
import ma.upf.helpdesk.dto.TicketFiltre;
import ma.upf.helpdesk.dto.TicketResponse;
import ma.upf.helpdesk.dto.TicketUpdateRequest;
import ma.upf.helpdesk.exception.BusinessRuleException;
import ma.upf.helpdesk.exception.InvalidRequestException;
import ma.upf.helpdesk.exception.ResourceNotFoundException;
import ma.upf.helpdesk.repository.TechnicienRepository;
import ma.upf.helpdesk.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    private static final int MAX_TICKETS = 3;

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private TechnicienRepository technicienRepository;
    @Mock
    private HistoriqueService historiqueService;
    @Mock
    private CommentaireService commentaireService;

    private TicketService service;

    @BeforeEach
    void setUp() {
        service = new TicketService(ticketRepository, technicienRepository, historiqueService,
                commentaireService, MAX_TICKETS);
    }

    // ---------------------------------------------------------------- fixtures

    private static Ticket ticket(Long id, StatutTicket statut, Categorie categorie) {
        Ticket t = new Ticket("Panne reseau", "Plus de reseau au 2e etage", Priorite.HAUTE, categorie,
                "user@upf.ac.ma");
        t.setId(id);
        t.setStatut(statut);
        return t;
    }

    private static Technicien technicien(Long id, Categorie specialite, boolean disponible) {
        Technicien t = new Technicien("Benali", "Youssef", "y.benali@helpdesk.local", specialite);
        t.setId(id);
        t.setDisponible(disponible);
        return t;
    }

    private void ticketExiste(Ticket t) {
        when(ticketRepository.findById(t.getId())).thenReturn(Optional.of(t));
    }

    // ---------------------------------------------------------------- creation

    @Nested
    @DisplayName("Creation")
    class Creation {

        @Test
        @DisplayName("R1 - un ticket est cree au statut OUVERT, sans technicien, et trace dans l'historique")
        void creeAuStatutOuvert() {
            when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
                Ticket t = inv.getArgument(0);
                t.setId(1L);
                return t;
            });

            TicketResponse reponse = service.creer(new TicketCreateRequest("  Panne reseau  ",
                    "Plus de reseau au 2e etage", Priorite.CRITIQUE, Categorie.RESEAU, " User@UPF.ac.ma "));

            assertThat(reponse.id()).isEqualTo(1L);
            assertThat(reponse.statut()).isEqualTo(StatutTicket.OUVERT);
            assertThat(reponse.titre()).isEqualTo("Panne reseau");
            assertThat(reponse.demandeur()).isEqualTo("user@upf.ac.ma");
            assertThat(reponse.technicien()).isNull();
            assertThat(reponse.transitionsPossibles()).containsExactly(StatutTicket.EN_COURS);
            verify(historiqueService).enregistrer(any(Ticket.class), eq(TypeAction.CREATION), isNull(),
                    eq("OUVERT"));
        }
    }

    // ---------------------------------------------------------------- consultation

    @Nested
    @DisplayName("Consultation")
    class Consultation {

        @Test
        void obtenirRetourneLeTicket() {
            ticketExiste(ticket(5L, StatutTicket.OUVERT, Categorie.RESEAU));

            assertThat(service.obtenir(5L).id()).isEqualTo(5L);
        }

        @Test
        void obtenirTicketInexistantLeve404() {
            when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.obtenir(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");
        }

        @Test
        @SuppressWarnings("unchecked")
        void rechercherRetourneUnePage() {
            Pageable pageable = PageRequest.of(0, 10);
            when(ticketRepository.findAll(any(Specification.class), eq(pageable)))
                    .thenReturn(new PageImpl<>(List.of(ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU)),
                            pageable, 1));

            PageResponse<TicketResponse> page = service.rechercher(
                    new TicketFiltre(StatutTicket.OUVERT, null, null, null, null, "reseau"), pageable);

            assertThat(page.totalElements()).isEqualTo(1);
            assertThat(page.content()).extracting(TicketResponse::id).containsExactly(1L);
        }
    }

    // ---------------------------------------------------------------- modification

    @Nested
    @DisplayName("Modification")
    class Modification {

        @Test
        @DisplayName("R6 - un ticket FERME ne peut plus etre modifie")
        void ticketFermeNonModifiable() {
            ticketExiste(ticket(1L, StatutTicket.FERME, Categorie.RESEAU));

            assertThatThrownBy(() -> service.modifier(1L, new TicketUpdateRequest("Nouveau titre",
                    "Nouvelle description", Priorite.BASSE, Categorie.RESEAU)))
                    .isInstanceOf(BusinessRuleException.class);
            verifyNoInteractions(historiqueService);
        }

        @Test
        @DisplayName("Changer la priorite est trace dans l'historique")
        void changementPrioriteTrace() {
            Ticket t = ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU);
            ticketExiste(t);

            TicketResponse r = service.modifier(1L, new TicketUpdateRequest(t.getTitre(), t.getDescription(),
                    Priorite.CRITIQUE, Categorie.RESEAU));

            assertThat(r.priorite()).isEqualTo(Priorite.CRITIQUE);
            verify(historiqueService).enregistrer(t, TypeAction.CHANGEMENT_PRIORITE, "HAUTE", "CRITIQUE");
            verify(historiqueService, never()).enregistrer(eq(t), eq(TypeAction.MODIFICATION), any(), any());
        }

        @Test
        @DisplayName("Changer titre, description et categorie d'un ticket non assigne")
        void modificationComplete() {
            Ticket t = ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU);
            ticketExiste(t);

            TicketResponse r = service.modifier(1L, new TicketUpdateRequest("Ecran noir",
                    "L'ecran reste noir au demarrage", Priorite.HAUTE, Categorie.MATERIEL));

            assertThat(r.titre()).isEqualTo("Ecran noir");
            assertThat(r.categorie()).isEqualTo(Categorie.MATERIEL);
            verify(historiqueService).enregistrer(t, TypeAction.CHANGEMENT_CATEGORIE, "RESEAU", "MATERIEL");
            verify(historiqueService).enregistrer(eq(t), eq(TypeAction.MODIFICATION), isNull(), anyString());
        }

        @Test
        @DisplayName("La categorie doit rester compatible avec la specialite du technicien assigne")
        void categorieIncompatibleAvecTechnicien() {
            Ticket t = ticket(1L, StatutTicket.EN_COURS, Categorie.RESEAU);
            t.setTechnicien(technicien(10L, Categorie.RESEAU, true));
            ticketExiste(t);

            assertThatThrownBy(() -> service.modifier(1L, new TicketUpdateRequest(t.getTitre(),
                    t.getDescription(), Priorite.HAUTE, Categorie.LOGICIEL)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("specialite");
        }
    }

    // ---------------------------------------------------------------- statut

    @Nested
    @DisplayName("Changement de statut")
    class ChangementStatut {

        @Test
        @DisplayName("R2 - une transition interdite est refusee (OUVERT -> RESOLU)")
        void transitionInterdite() {
            ticketExiste(ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU));

            assertThatThrownBy(() -> service.changerStatut(1L,
                    new ChangementStatutRequest(StatutTicket.RESOLU, "fait", null)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("OUVERT -> RESOLU");
        }

        @Test
        @DisplayName("R2 - un ticket FERME ne peut plus changer de statut")
        void ticketFermeBloque() {
            ticketExiste(ticket(1L, StatutTicket.FERME, Categorie.RESEAU));

            assertThatThrownBy(() -> service.changerStatut(1L,
                    new ChangementStatutRequest(StatutTicket.EN_COURS, null, null)))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        @DisplayName("R3 - un ticket non assigne ne peut pas passer EN_COURS")
        void enCoursSansTechnicien() {
            ticketExiste(ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU));

            assertThatThrownBy(() -> service.changerStatut(1L,
                    new ChangementStatutRequest(StatutTicket.EN_COURS, null, null)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("assigne");
        }

        @Test
        @DisplayName("R3 - un ticket assigne passe EN_COURS et la transition est tracee")
        void priseEnCharge() {
            Ticket t = ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU);
            t.setTechnicien(technicien(10L, Categorie.RESEAU, true));
            ticketExiste(t);

            TicketResponse r = service.changerStatut(1L,
                    new ChangementStatutRequest(StatutTicket.EN_COURS, null, null));

            assertThat(r.statut()).isEqualTo(StatutTicket.EN_COURS);
            verify(historiqueService).enregistrer(t, TypeAction.CHANGEMENT_STATUT, "OUVERT", "EN_COURS");
            verifyNoInteractions(commentaireService);
        }

        @Test
        @DisplayName("R4 - resoudre sans commentaire est refuse (400)")
        void resolutionSansCommentaire() {
            Ticket t = ticket(1L, StatutTicket.EN_COURS, Categorie.RESEAU);
            t.setTechnicien(technicien(10L, Categorie.RESEAU, true));
            ticketExiste(t);

            assertThatThrownBy(() -> service.changerStatut(1L,
                    new ChangementStatutRequest(StatutTicket.RESOLU, "   ", null)))
                    .isInstanceOf(InvalidRequestException.class);
            assertThat(t.getStatut()).isEqualTo(StatutTicket.EN_COURS);
            assertThat(t.getDateResolution()).isNull();
        }

        @Test
        @DisplayName("R4 - resoudre renseigne la date de resolution et ajoute le commentaire du technicien")
        void resolutionAvecCommentaire() {
            Ticket t = ticket(1L, StatutTicket.EN_COURS, Categorie.RESEAU);
            t.setTechnicien(technicien(10L, Categorie.RESEAU, true));
            ticketExiste(t);

            TicketResponse r = service.changerStatut(1L,
                    new ChangementStatutRequest(StatutTicket.RESOLU, " Borne redemarree ", null));

            assertThat(r.statut()).isEqualTo(StatutTicket.RESOLU);
            assertThat(r.dateResolution()).isNotNull();
            verify(commentaireService).ajouterSansControle(t, "Youssef Benali", "Borne redemarree");
        }

        @Test
        @DisplayName("L'auteur explicite du commentaire est utilise s'il est fourni")
        void auteurExplicite() {
            Ticket t = ticket(1L, StatutTicket.EN_COURS, Categorie.RESEAU);
            t.setTechnicien(technicien(10L, Categorie.RESEAU, true));
            ticketExiste(t);

            service.changerStatut(1L, new ChangementStatutRequest(StatutTicket.EN_ATTENTE,
                    "En attente de piece", "Chef d'equipe"));

            verify(commentaireService).ajouterSansControle(t, "Chef d'equipe", "En attente de piece");
        }

        @Test
        @DisplayName("La reouverture d'un ticket RESOLU efface la date de resolution")
        void reouvertureEffaceDateResolution() {
            Ticket t = ticket(1L, StatutTicket.RESOLU, Categorie.RESEAU);
            t.setTechnicien(technicien(10L, Categorie.RESEAU, true));
            t.setDateResolution(LocalDateTime.now().minusDays(1));
            ticketExiste(t);

            TicketResponse r = service.changerStatut(1L,
                    new ChangementStatutRequest(StatutTicket.EN_COURS, null, null));

            assertThat(r.dateResolution()).isNull();
        }

        @Test
        @DisplayName("Fermer un ticket resolu conserve la date de resolution")
        void fermetureConserveDateResolution() {
            Ticket t = ticket(1L, StatutTicket.RESOLU, Categorie.RESEAU);
            LocalDateTime resolution = LocalDateTime.now().minusHours(2);
            t.setDateResolution(resolution);
            ticketExiste(t);

            TicketResponse r = service.changerStatut(1L,
                    new ChangementStatutRequest(StatutTicket.FERME, "Valide par l'utilisateur", null));

            assertThat(r.statut()).isEqualTo(StatutTicket.FERME);
            assertThat(r.dateResolution()).isEqualTo(resolution);
            verify(commentaireService).ajouterSansControle(t, TicketService.AUTEUR_SYSTEME,
                    "Valide par l'utilisateur");
        }
    }

    // ---------------------------------------------------------------- assignation

    @Nested
    @DisplayName("Assignation")
    class Assignation {

        @Test
        @DisplayName("R5 - assignation nominale a un technicien disponible de la bonne specialite")
        void assignationNominale() {
            Ticket t = ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU);
            ticketExiste(t);
            Technicien tech = technicien(10L, Categorie.RESEAU, true);
            when(technicienRepository.findById(10L)).thenReturn(Optional.of(tech));
            when(ticketRepository.countByTechnicienIdAndStatutIn(10L, StatutTicket.ACTIFS))
                    .thenReturn((long) MAX_TICKETS - 1);

            TicketResponse r = service.assigner(1L, 10L);

            assertThat(r.technicien().id()).isEqualTo(10L);
            assertThat(r.technicien().nomComplet()).isEqualTo("Youssef Benali");
            verify(historiqueService).enregistrer(t, TypeAction.ASSIGNATION, null, "Youssef Benali");
        }

        @Test
        @DisplayName("R5 - la reassignation trace l'ancien technicien")
        void reassignation() {
            Ticket t = ticket(1L, StatutTicket.EN_COURS, Categorie.RESEAU);
            Technicien ancien = technicien(10L, Categorie.RESEAU, true);
            t.setTechnicien(ancien);
            ticketExiste(t);
            Technicien nouveau = new Technicien("Amrani", "Salma", "s.amrani@helpdesk.local", Categorie.RESEAU);
            nouveau.setId(11L);
            when(technicienRepository.findById(11L)).thenReturn(Optional.of(nouveau));
            when(ticketRepository.countByTechnicienIdAndStatutIn(11L, StatutTicket.ACTIFS)).thenReturn(0L);

            service.assigner(1L, 11L);

            verify(historiqueService).enregistrer(t, TypeAction.ASSIGNATION, "Youssef Benali", "Salma Amrani");
        }

        @Test
        @DisplayName("R5 - technicien indisponible refuse")
        void technicienIndisponible() {
            ticketExiste(ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU));
            when(technicienRepository.findById(10L))
                    .thenReturn(Optional.of(technicien(10L, Categorie.RESEAU, false)));

            assertThatThrownBy(() -> service.assigner(1L, 10L))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("disponible");
        }

        @Test
        @DisplayName("R5 - specialite differente de la categorie refusee")
        void specialiteIncompatible() {
            ticketExiste(ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU));
            when(technicienRepository.findById(10L))
                    .thenReturn(Optional.of(technicien(10L, Categorie.LOGICIEL, true)));

            assertThatThrownBy(() -> service.assigner(1L, 10L))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("specialite");
        }

        @Test
        @DisplayName("R5 - cas limite : charge maximale atteinte refusee")
        void chargeMaximaleAtteinte() {
            ticketExiste(ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU));
            when(technicienRepository.findById(10L))
                    .thenReturn(Optional.of(technicien(10L, Categorie.RESEAU, true)));
            when(ticketRepository.countByTechnicienIdAndStatutIn(10L, StatutTicket.ACTIFS))
                    .thenReturn((long) MAX_TICKETS);

            assertThatThrownBy(() -> service.assigner(1L, 10L))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("charge maximale");
        }

        @Test
        @DisplayName("Assigner au technicien deja assigne est refuse")
        void dejaAssigne() {
            Ticket t = ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU);
            Technicien tech = technicien(10L, Categorie.RESEAU, true);
            t.setTechnicien(tech);
            ticketExiste(t);
            when(technicienRepository.findById(10L)).thenReturn(Optional.of(tech));

            assertThatThrownBy(() -> service.assigner(1L, 10L))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("deja assigne");
        }

        @ParameterizedTest
        @EnumSource(value = StatutTicket.class, names = {"RESOLU", "FERME"})
        @DisplayName("R6 - un ticket RESOLU ou FERME ne peut plus etre assigne")
        void ticketTermineNonAssignable(StatutTicket statut) {
            ticketExiste(ticket(1L, statut, Categorie.RESEAU));

            assertThatThrownBy(() -> service.assigner(1L, 10L)).isInstanceOf(BusinessRuleException.class);
            verifyNoInteractions(technicienRepository);
        }

        @Test
        void technicienInexistantLeve404() {
            ticketExiste(ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU));
            when(technicienRepository.findById(10L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.assigner(1L, 10L)).isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("Techniciens eligibles : exclut l'actuel et les surcharges, tries par charge croissante")
        void techniciensEligibles() {
            Ticket t = ticket(1L, StatutTicket.OUVERT, Categorie.RESEAU);
            Technicien actuel = technicien(10L, Categorie.RESEAU, true);
            t.setTechnicien(actuel);
            ticketExiste(t);
            Technicien charge = new Technicien("Zeroual", "Ali", "a@x.ma", Categorie.RESEAU);
            charge.setId(11L);
            Technicien libre = new Technicien("Amrani", "Salma", "s@x.ma", Categorie.RESEAU);
            libre.setId(12L);
            Technicien sature = new Technicien("Bennani", "Hind", "h@x.ma", Categorie.RESEAU);
            sature.setId(13L);
            when(technicienRepository.findBySpecialiteAndDisponibleTrue(Categorie.RESEAU))
                    .thenReturn(List.of(actuel, charge, libre, sature));
            when(ticketRepository.countByTechnicienIdAndStatutIn(11L, StatutTicket.ACTIFS)).thenReturn(2L);
            when(ticketRepository.countByTechnicienIdAndStatutIn(12L, StatutTicket.ACTIFS)).thenReturn(0L);
            when(ticketRepository.countByTechnicienIdAndStatutIn(13L, StatutTicket.ACTIFS))
                    .thenReturn((long) MAX_TICKETS);

            List<TechnicienResponse> eligibles = service.techniciensEligibles(1L);

            assertThat(eligibles).extracting(TechnicienResponse::id).containsExactly(12L, 11L);
        }
    }

    // ---------------------------------------------------------------- suppression

    @Nested
    @DisplayName("Suppression")
    class Suppression {

        @ParameterizedTest
        @EnumSource(value = StatutTicket.class, names = {"EN_COURS", "EN_ATTENTE"})
        @DisplayName("R7 - un ticket en cours de traitement ne peut pas etre supprime")
        void suppressionInterdite(StatutTicket statut) {
            ticketExiste(ticket(1L, statut, Categorie.RESEAU));

            assertThatThrownBy(() -> service.supprimer(1L)).isInstanceOf(BusinessRuleException.class);
            verify(ticketRepository, never()).delete(any(Ticket.class));
        }

        @ParameterizedTest
        @EnumSource(value = StatutTicket.class, names = {"OUVERT", "RESOLU", "FERME"})
        void suppressionAutorisee(StatutTicket statut) {
            Ticket t = ticket(1L, statut, Categorie.RESEAU);
            ticketExiste(t);

            service.supprimer(1L);

            ArgumentCaptor<Ticket> captor = ArgumentCaptor.forClass(Ticket.class);
            verify(ticketRepository).delete(captor.capture());
            assertThat(captor.getValue().getId()).isEqualTo(1L);
        }
    }
}
