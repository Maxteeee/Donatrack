package ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.DomainException;

public class TransicionEstadoInvalidaException extends DomainException {
    public TransicionEstadoInvalidaException(String estadoActual, String accionIntentada) {
        super(
                String.format(
                        "No se puede realizar la acción '%s' en una donación que se encuentra en estado '%s'",
                        accionIntentada, estadoActual));
    }
}
