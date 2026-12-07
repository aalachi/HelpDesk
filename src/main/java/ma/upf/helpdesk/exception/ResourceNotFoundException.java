package ma.upf.helpdesk.exception;

/** Ressource introuvable : HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String ressource, Long id) {
        super(ressource + " introuvable (id=" + id + ")");
    }
}
