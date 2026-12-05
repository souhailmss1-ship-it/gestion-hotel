package tn.gestionhotel.hotel.exception;

/**
 * Exception levée lorsqu'un utilisateur n'est pas authentifié.
 * Correspond au code HTTP 401.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
