package ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain;

// 400
public class ValidationException extends DomainException {
    public ValidationException(String message) {
        super(message);
    }
}
