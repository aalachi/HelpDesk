package ma.upf.helpdesk.domain;

/**
 * Domaine technique : categorie d'un ticket et specialite d'un technicien.
 * Un ticket ne peut etre assigne qu'a un technicien de la meme specialite.
 */
public enum Categorie {
    RESEAU,
    MATERIEL,
    LOGICIEL,
    SECURITE,
    MESSAGERIE
}
