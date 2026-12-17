package ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api;

// 401
public class UnauthorizedException extends DomainException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
