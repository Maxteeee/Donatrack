package ar.edu.utn.frba.ddsi.frontend.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoMision;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

class IncentivosRestClientTest {

    private MockRestServiceServer server;
    private IncentivosRestClient client;

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new IncentivosRestClient(builder, "http://localhost:8082");
    }

    @Test
    void consultaResumenDelDonanteYMapeaProgresoCatalogoYFechas() {
        server.expect(requestTo("http://localhost:8082/incentivos/7/resumen"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                        {"insigniasGanadas":1,"insigniasTotales":3,"misiones":[
                          {"misionId":10,"nombre":"Actual","descripcion":"Cinco entregas",
                           "insigniaRecompensa":"Solidario","cantidadActual":2,"cantidadObjetivo":5,
                           "estado":"EN_CURSO","futura":false},
                          {"misionId":11,"nombre":"Completada","descripcion":"Primer logro",
                           "insigniaRecompensa":"Iniciador","cantidadActual":1,"cantidadObjetivo":1,
                           "estado":"COMPLETADA","futura":false},
                          {"misionId":12,"nombre":"Futura","descripcion":"Siguiente logro",
                           "insigniaRecompensa":"Constante","cantidadActual":0,"cantidadObjetivo":3,
                           "estado":"PENDIENTE","futura":true}],"insignias":[
                          {"insigniaId":20,"imagen":"uno.svg","textoDescriptivo":"Iniciador",
                           "ganada":true,"fechaGanada":"2026-10-10"},
                          {"insigniaId":21,"imagen":"dos.svg","textoDescriptivo":"Solidario",
                           "ganada":false,"fechaGanada":null},
                          {"insigniaId":22,"imagen":"tres.svg","textoDescriptivo":"Constante",
                           "ganada":false,"fechaGanada":null}]}
                        """,
                                MediaType.APPLICATION_JSON));

        var resumen = client.obtenerProgresoIncentivos(7L);

        assertEquals(1, resumen.insigniasGanadas());
        assertEquals(3, resumen.insigniasTotales());
        assertEquals(3, resumen.misiones().size());
        assertEquals(10L, resumen.misiones().getFirst().misionId());
        assertEquals(2, resumen.misiones().getFirst().cantidadActual());
        assertEquals(5, resumen.misiones().getFirst().cantidadObjetivo());
        assertEquals(EstadoMision.EN_CURSO, resumen.misiones().getFirst().estado());
        assertFalse(resumen.misiones().getFirst().futura());
        assertTrue(resumen.misiones().get(1).estaCompleta());
        assertTrue(resumen.misiones().getLast().futura());
        assertEquals(3, resumen.insignias().size());
        assertEquals(LocalDate.of(2026, 10, 10), resumen.insignias().getFirst().fechaGanada());
        assertEquals("uno.svg", resumen.insignias().getFirst().imagen());
        assertFalse(resumen.insignias().getLast().ganada());
        server.verify();
    }

    @Test
    void resumenConListasVaciasEsValido() {
        esperar()
                .andRespond(
                        withSuccess(
                                """
                {"insigniasGanadas":0,"insigniasTotales":0,"misiones":[],"insignias":[]}
                """,
                                MediaType.APPLICATION_JSON));
        assertTrue(client.obtenerProgresoIncentivos(1L).misiones().isEmpty());
        server.verify();
    }

    @Test
    void perfilInexistenteConserva404() {
        esperar().andRespond(withResourceNotFound());
        assertError(HttpStatus.NOT_FOUND);
    }

    @Test
    void falloBackendDevuelve502SinMock() {
        esperar().andRespond(withServerError());
        assertError(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void cuerpoAusenteDevuelve502() {
        esperar().andRespond(withNoContent());
        assertError(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void listasAusentesNoSeConfundenConCatalogoVacio() {
        esperar().andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertError(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void estadoDesconocidoEsErrorDeContrato() {
        esperar()
                .andRespond(
                        withSuccess(
                                """
                {"misiones":[{"estado":"DESCONOCIDO"}],"insignias":[]}
                """,
                                MediaType.APPLICATION_JSON));
        assertError(HttpStatus.BAD_GATEWAY);
    }

    private org.springframework.test.web.client.ResponseActions esperar() {
        return server.expect(requestTo("http://localhost:8082/incentivos/1/resumen"));
    }

    private void assertError(HttpStatus estado) {
        var error =
                assertThrows(
                        ResponseStatusException.class, () -> client.obtenerProgresoIncentivos(1L));
        assertEquals(estado, error.getStatusCode());
        server.verify();
    }
}
