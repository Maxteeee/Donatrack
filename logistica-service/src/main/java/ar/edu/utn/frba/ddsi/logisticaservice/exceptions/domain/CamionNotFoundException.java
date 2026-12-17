package ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain;

public class CamionNotFoundException extends NotFoundException {
    public CamionNotFoundException(String id) {
        super("No se encontró un camión con el id: " + id);
    }
}
