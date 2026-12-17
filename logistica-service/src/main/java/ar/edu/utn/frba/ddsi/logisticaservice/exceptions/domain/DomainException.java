package ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain;

public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
