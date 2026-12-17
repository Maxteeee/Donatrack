package ar.edu.utn.frba.ddsi.incentivos.exceptions.domain;

public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
