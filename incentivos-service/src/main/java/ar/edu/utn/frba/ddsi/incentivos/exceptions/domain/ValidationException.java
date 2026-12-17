package ar.edu.utn.frba.ddsi.incentivos.exceptions.domain;

// 400
public class ValidationException extends DomainException {
    public ValidationException(String message) {
        super(message);
    }
}
