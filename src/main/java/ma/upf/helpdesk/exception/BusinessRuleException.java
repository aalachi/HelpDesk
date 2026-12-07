package ma.upf.helpdesk.exception;

/** Violation d'une regle metier ou conflit avec l'etat courant : HTTP 409. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
