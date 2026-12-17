package ar.edu.utn.frba.ddsi.frontend.integration;

/**
 * Falló la comunicación con el servicio de autenticación. El mensaje es apto para mostrarsele al
 * usuario, por lo que los controllers lo exponen directamente en el formulario.
 */
public class AuthIntegrationException extends RuntimeException {

    public AuthIntegrationException(String message) {
        super(message);
    }

    public AuthIntegrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
