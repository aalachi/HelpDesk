package ma.upf.helpdesk.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class StatutTicketTest {

    @ParameterizedTest(name = "{0} -> {1} autorisee")
    @CsvSource({
            "OUVERT, EN_COURS",
            "EN_COURS, EN_ATTENTE",
            "EN_COURS, RESOLU",
            "EN_ATTENTE, EN_COURS",
            "RESOLU, FERME",
            "RESOLU, EN_COURS"
    })
    void transitionsAutorisees(StatutTicket depart, StatutTicket cible) {
        assertThat(depart.peutPasserA(cible)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1} interdite")
    @CsvSource({
            "OUVERT, RESOLU",
            "OUVERT, FERME",
            "OUVERT, OUVERT",
            "EN_COURS, FERME",
            "EN_ATTENTE, RESOLU",
            "FERME, EN_COURS",
            "FERME, OUVERT"
    })
    void transitionsInterdites(StatutTicket depart, StatutTicket cible) {
        assertThat(depart.peutPasserA(cible)).isFalse();
    }

    @Test
    void transitionVersNullEstInterdite() {
        assertThat(StatutTicket.OUVERT.peutPasserA(null)).isFalse();
    }

    @Test
    void unTicketFermeNaPlusAucuneTransition() {
        assertThat(StatutTicket.FERME.transitionsPossibles()).isEmpty();
    }

    @Test
    void statutsActifs() {
        assertThat(StatutTicket.OUVERT.estActif()).isTrue();
        assertThat(StatutTicket.EN_COURS.estActif()).isTrue();
        assertThat(StatutTicket.EN_ATTENTE.estActif()).isTrue();
        assertThat(StatutTicket.RESOLU.estActif()).isFalse();
        assertThat(StatutTicket.FERME.estActif()).isFalse();
    }
}
