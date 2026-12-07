package ma.upf.helpdesk.exception;

/** Contrainte d'unicite violee : HTTP 409. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
