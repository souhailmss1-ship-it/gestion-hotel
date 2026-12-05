package tn.gestionhotel.hotel.exception;

/**
 * Exception levée lorsqu'une ressource demandée n'existe pas.
 * Correspond au code HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String resource, int id) {
        super(resource + " avec l'identifiant " + id + " introuvable.");
    }
}
