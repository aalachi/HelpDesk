package ma.upf.helpdesk.config;

import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.Priorite;
import ma.upf.helpdesk.domain.StatutTicket;
import ma.upf.helpdesk.dto.ChangementStatutRequest;
import ma.upf.helpdesk.dto.CommentaireRequest;
import ma.upf.helpdesk.dto.TechnicienRequest;
import ma.upf.helpdesk.dto.TicketCreateRequest;
import ma.upf.helpdesk.repository.TechnicienRepository;
import ma.upf.helpdesk.repository.TicketRepository;
import ma.upf.helpdesk.service.CommentaireService;
import ma.upf.helpdesk.service.TechnicienService;
import ma.upf.helpdesk.service.TicketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Jeu de donnees de demonstration, charge uniquement si la base est vide. */
@Component
@ConditionalOnProperty(name = "helpdesk.demo-data", havingValue = "true")
public class DemoDataInitializer implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DemoDataInitializer.class);

    private final TechnicienRepository technicienRepository;
    private final TicketRepository ticketRepository;
    private final TechnicienService technicienService;
    private final TicketService ticketService;
    private final CommentaireService commentaireService;

    public DemoDataInitializer(TechnicienRepository technicienRepository, TicketRepository ticketRepository,
                               TechnicienService technicienService, TicketService ticketService,
                               CommentaireService commentaireService) {
        this.technicienRepository = technicienRepository;
        this.ticketRepository = ticketRepository;
        this.technicienService = technicienService;
        this.ticketService = ticketService;
        this.commentaireService = commentaireService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (technicienRepository.count() > 0 || ticketRepository.count() > 0) {
            return;
        }
        LOG.info("Chargement du jeu de donnees de demonstration");

        Long reseau = technicienService.creer(new TechnicienRequest("Benali", "Youssef",
                "y.benali@helpdesk.local", "0612345678", Categorie.RESEAU, true)).id();
        technicienService.creer(new TechnicienRequest("Amrani", "Salma",
                "s.amrani@helpdesk.local", null, Categorie.RESEAU, true));
        Long materiel = technicienService.creer(new TechnicienRequest("Idrissi", "Karim",
                "k.idrissi@helpdesk.local", "0698765432", Categorie.MATERIEL, true)).id();
        Long logiciel = technicienService.creer(new TechnicienRequest("Tazi", "Nadia",
                "n.tazi@helpdesk.local", null, Categorie.LOGICIEL, true)).id();
        technicienService.creer(new TechnicienRequest("Alaoui", "Omar",
                "o.alaoui@helpdesk.local", null, Categorie.SECURITE, false));
        technicienService.creer(new TechnicienRequest("Fassi", "Leila",
                "l.fassi@helpdesk.local", null, Categorie.MESSAGERIE, true));

        Long t1 = ticketService.creer(new TicketCreateRequest("Coupure Wi-Fi au 2e etage",
                "Plus aucun poste du 2e etage n'accede au reseau sans fil depuis ce matin.",
                Priorite.CRITIQUE, Categorie.RESEAU, "direction@upf.ac.ma")).id();
        ticketService.assigner(t1, reseau);
        ticketService.changerStatut(t1, new ChangementStatutRequest(StatutTicket.EN_COURS,
                "Diagnostic en cours sur la borne AP-2B.", null));

        Long t2 = ticketService.creer(new TicketCreateRequest("Imprimante bloquee salle B12",
                "L'imprimante affiche une erreur de bourrage papier en permanence.",
                Priorite.MOYENNE, Categorie.MATERIEL, "secretariat@upf.ac.ma")).id();
        ticketService.assigner(t2, materiel);
        ticketService.changerStatut(t2, new ChangementStatutRequest(StatutTicket.EN_COURS, null, null));
        ticketService.changerStatut(t2, new ChangementStatutRequest(StatutTicket.RESOLU,
                "Rouleau d'entrainement remplace, impression testee avec succes.", null));

        Long t3 = ticketService.creer(new TicketCreateRequest("Licence Office expiree",
                "Le poste du laboratoire L3 indique que la licence Office a expire.",
                Priorite.HAUTE, Categorie.LOGICIEL, "labo.info@upf.ac.ma")).id();
        ticketService.assigner(t3, logiciel);
        commentaireService.ajouter(t3, new CommentaireRequest("labo.info@upf.ac.ma",
                "Le probleme concerne aussi les postes L3-04 et L3-05."));

        ticketService.creer(new TicketCreateRequest("Mot de passe messagerie oublie",
                "Un enseignant ne parvient plus a se connecter a sa boite mail.",
                Priorite.BASSE, Categorie.MESSAGERIE, "prof.martin@upf.ac.ma"));
        ticketService.creer(new TicketCreateRequest("Tentative de phishing signalee",
                "Plusieurs etudiants ont recu un email frauduleux imitant le portail.",
                Priorite.CRITIQUE, Categorie.SECURITE, "scolarite@upf.ac.ma"));
    }
}
