package ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api;

// 400
public class ValidationException extends DomainException {
    public ValidationException(String message) {
        super(message);
    }
}
