package tn.gestionhotel.hotel.exception;

/**
 * Exception levée lors d'une violation d'une règle métier.
 * Correspond au code HTTP 400.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
