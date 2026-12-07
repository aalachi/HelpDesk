package ma.upf.helpdesk.exception;

/** Requete invalide detectee par la couche metier : HTTP 400. */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
