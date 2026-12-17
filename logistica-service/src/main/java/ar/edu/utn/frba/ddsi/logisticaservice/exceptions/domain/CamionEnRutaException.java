package ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain;

public class CamionEnRutaException extends BusinessRuleException {
    public CamionEnRutaException(String accion) {
        super("No se puede " + accion + " un camión porque actualmente tiene una ruta activa.");
    }
}
