package ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain;

// 404
public class NotFoundException extends DomainException {
    public NotFoundException(String message) {
        super(message);
    }
}
