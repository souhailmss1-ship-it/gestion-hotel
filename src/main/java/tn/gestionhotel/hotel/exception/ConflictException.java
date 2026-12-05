package tn.gestionhotel.hotel.exception;

/**
 * Exception levée lors d'un conflit de données (doublon, chevauchement de réservation, etc.).
 * Correspond au code HTTP 409.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
