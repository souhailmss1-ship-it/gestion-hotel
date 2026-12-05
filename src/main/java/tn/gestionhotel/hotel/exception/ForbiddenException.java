package tn.gestionhotel.hotel.exception;

/**
 * Exception levée lorsqu'un utilisateur n'a pas les droits nécessaires.
 * Correspond au code HTTP 403.
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
