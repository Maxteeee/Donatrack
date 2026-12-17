package ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain;

public class PatenteDuplicadaException extends BusinessRuleException {
    public PatenteDuplicadaException(String patente) {
        super("Ya existe un camión registrado con la patente: " + patente);
    }
}
