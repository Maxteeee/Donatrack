package ar.edu.utn.frba.ddsi.frontend.integration;

import org.springframework.web.client.RestClientException;

/** Una respuesta recibida no permite construir una página completa y confiable. */
public class LecturaDepositoException extends RestClientException {
    public LecturaDepositoException() {
        super("No se pudo leer la página de donaciones");
    }
}
