package ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api;

// 400
public class ValidationException extends DomainException {
    public ValidationException(String message) {
        super(message);
    }
}
