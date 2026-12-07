package ma.upf.helpdesk.domain;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cycle de vie d'un ticket.
 *
 * <pre>
 * OUVERT ──► EN_COURS ──► RESOLU ──► FERME
 *               ▲  │         │
 *               │  ▼         │ (reouverture)
 *            EN_ATTENTE      │
 *               ▲────────────┘ (RESOLU ──► EN_COURS)
 * </pre>
 */
public enum StatutTicket {
    OUVERT,
    EN_COURS,
    EN_ATTENTE,
    RESOLU,
    FERME;

    /** Statuts pour lesquels un ticket compte dans la charge d'un technicien. */
    public static final Set<StatutTicket> ACTIFS =
            Collections.unmodifiableSet(EnumSet.of(OUVERT, EN_COURS, EN_ATTENTE));

    private static final Map<StatutTicket, Set<StatutTicket>> TRANSITIONS = new EnumMap<>(StatutTicket.class);

    static {
        TRANSITIONS.put(OUVERT, EnumSet.of(EN_COURS));
        TRANSITIONS.put(EN_COURS, EnumSet.of(EN_ATTENTE, RESOLU));
        TRANSITIONS.put(EN_ATTENTE, EnumSet.of(EN_COURS));
        TRANSITIONS.put(RESOLU, EnumSet.of(FERME, EN_COURS));
        TRANSITIONS.put(FERME, EnumSet.noneOf(StatutTicket.class));
    }

    public List<StatutTicket> transitionsPossibles() {
        return List.copyOf(TRANSITIONS.get(this));
    }

    public boolean peutPasserA(StatutTicket cible) {
        return cible != null && TRANSITIONS.get(this).contains(cible);
    }

    public boolean estActif() {
        return ACTIFS.contains(this);
    }
}
