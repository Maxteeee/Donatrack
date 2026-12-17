package ar.edu.utn.frba.ddsi.logisticaservice.controllers.advice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void servicioDependienteCaidoRespondeNoDisponibleYNoErrorInterno() {
        var respuesta =
                handler.handleServicioNoDisponible(
                        new ResourceAccessException("I/O error on PATCH request"));

        assertEquals(503, respuesta.getStatusCode().value());
        assertEquals("service_unavailable", respuesta.getBody().error());
    }
}
