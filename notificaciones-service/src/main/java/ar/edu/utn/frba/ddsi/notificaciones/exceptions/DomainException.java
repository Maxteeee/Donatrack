package ar.edu.utn.frba.ddsi.notificaciones.exceptions;

public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
