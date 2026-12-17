package ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api;

public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
