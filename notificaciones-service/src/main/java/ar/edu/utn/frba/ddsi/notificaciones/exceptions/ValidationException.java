package ar.edu.utn.frba.ddsi.notificaciones.exceptions;

// 400
public class ValidationException extends DomainException {
    public ValidationException(String message) {
        super(message);
    }
}
