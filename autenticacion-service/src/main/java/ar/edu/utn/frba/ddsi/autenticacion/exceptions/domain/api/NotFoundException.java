package ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api;

// 404
public class NotFoundException extends DomainException {
    public NotFoundException(String message) {
        super(message);
    }
}
