package ar.edu.utn.frba.ddsi.frontend.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

class EntidadRestClientTest {
    private static final String BASE = "http://localhost:8080";
    private MockRestServiceServer server;
    private EntidadRestClient client;

    @BeforeEach
    void preparar() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new EntidadRestClient(builder, BASE);
    }

    @Test
    void necesidadesMapeanUnidadFechaPeriodoYEstadoSinAlterarElOrden() {
        server.expect(requestTo(BASE + "/entidades-beneficiarias/3/necesidades"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                        [{"id":11,"categoria":"Alimentos","subcategoria":"Arroz","unidad":"KILOGRAMOS",
                          "tipo":"RECURRENTE","descripcion":"Arroz para el comedor","cantidadSolicitada":50.0,
                          "cantidadRecibida":12.5,"fechaCreacion":"2026-09-01","satisfecha":false,
                          "periodoTipo":"MES","periodoCantidad":1,"cantidadAsignada":50,"cantidadObjetivoEtapa":40,
                          "fechaInicioEtapa":"2026-10-01","fechaFinEtapa":"2026-11-01"},
                         {"id":10,"categoria":"Higiene","subcategoria":"Jabón","unidad":"UNIDADES",
                          "tipo":"EXTRAORDINARIA","descripcion":"Jabón","cantidadSolicitada":30.0,
                          "cantidadRecibida":30.0,"fechaCreacion":"2026-08-15","satisfecha":true,
                          "periodoTipo":null,"periodoCantidad":null,"cantidadAsignada":30,"cantidadObjetivoEtapa":30,
                          "fechaInicioEtapa":"2026-08-15","fechaFinEtapa":null}]
                        """,
                                MediaType.APPLICATION_JSON));

        var necesidades = client.obtenerNecesidades(3L);

        assertEquals(2, necesidades.size());
        var recurrente = necesidades.getFirst();
        assertEquals(11L, recurrente.id());
        assertTrue(recurrente.esRecurrente());
        assertEquals("kg", recurrente.unidad());
        assertEquals("01/09/2026", recurrente.fechaRegistrada());
        assertEquals("Cada mes", recurrente.periodo());
        assertEquals("12,5 de 40 kg", recurrente.progreso());
        assertEquals("27,5 kg", recurrente.faltante());
        assertEquals(50, recurrente.cantidadAsignada());
        assertEquals(40, recurrente.cantidadObjetivoEtapa());
        assertEquals("01/10/2026", recurrente.inicioPeriodo());
        assertEquals("01/11/2026", recurrente.proximaRenovacion());
        assertEquals("50 kg", recurrente.objetivoSiguientePeriodo());
        assertEquals("Pendiente de recepción", recurrente.estado());
        var extraordinaria = necesidades.getLast();
        assertFalse(extraordinaria.esRecurrente());
        assertNull(extraordinaria.periodo());
        assertEquals("Satisfecha", extraordinaria.estado());
        assertEquals("0 unidades", extraordinaria.faltante());
        assertNull(extraordinaria.fechaFinEtapa());
        server.verify();
    }

    @Test
    void altaRecurrenteEnviaElContratoDeNecesidadesConLaEntidadYElPeriodo() {
        server.expect(requestTo(BASE + "/necesidades"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(
                        content()
                                .json(
                                        """
                        {"entidadBeneficiariaId":3,"tipo":"RECURRENTE","periodoNecesidad":{"tipo":"MES","cantidad":2},
                         "descripcion":"Arroz para el comedor","subcategoriaId":7,"cantidadSolicitada":50.0}
                        """))
                .andRespond(
                        withStatus(HttpStatus.CREATED)
                                .contentType(MediaType.APPLICATION_JSON)
                                .body("{}"));

        client.crearNecesidad(3L, formulario("RECURRENTE", "MES", 2));

        server.verify();
    }

    @Test
    void altaExtraordinariaNoEnviaPeriodoAunqueElFormularioLoTraiga() {
        server.expect(requestTo(BASE + "/necesidades"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.tipo").value("EXTRAORDINARIA"))
                .andExpect(jsonPath("$.periodoNecesidad").doesNotExist())
                .andRespond(
                        withStatus(HttpStatus.CREATED)
                                .contentType(MediaType.APPLICATION_JSON)
                                .body("{}"));

        client.crearNecesidad(3L, formulario("EXTRAORDINARIA", "MES", 2));

        server.verify();
    }

    @Test
    void rechazoDelBackendConservaSuMensajeYFalloDeServidorNo() {
        server.expect(requestTo(BASE + "/necesidades"))
                .andRespond(
                        withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(
                                        """
                        {"error":"business_rule_violation","message":"Las necesidades recurrentes deben tener un periodo",
                         "timestamp":"2026-10-13T12:00:00Z"}
                        """));
        server.expect(requestTo(BASE + "/necesidades")).andRespond(withServerError());

        var rechazo =
                assertThrows(
                        ResponseStatusException.class,
                        () -> client.crearNecesidad(3L, formulario("RECURRENTE", "MES", 1)));
        assertEquals(HttpStatus.BAD_REQUEST, rechazo.getStatusCode());
        assertEquals("Las necesidades recurrentes deben tener un periodo", rechazo.getReason());

        var caida =
                assertThrows(
                        ResponseStatusException.class,
                        () -> client.crearNecesidad(3L, formulario("RECURRENTE", "MES", 1)));
        assertEquals(HttpStatus.BAD_GATEWAY, caida.getStatusCode());
        assertEquals("No se pudo registrar la necesidad", caida.getReason());
        server.verify();
    }

    @Test
    void edicionYBorradoUsanElRecursoDeLaNecesidad() {
        server.expect(requestTo(BASE + "/necesidades/11"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(
                        content()
                                .json(
                                        """
                        {"descripcion":"Arroz integral","cantidadSolicitada":80.0}
                        """))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/necesidades/11"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        client.actualizarNecesidad(11L, "  Arroz integral ", 80.0);
        client.eliminarNecesidad(11L);

        server.verify();
    }

    @Test
    void edicionRechazadaCon422ConservaMensajeDelBackend() {
        String mensaje =
                "No se puede modificar la cantidad de una necesidad extraordinaria. Para solicitar una cantidad diferente, creá una nueva necesidad.";
        server.expect(requestTo(BASE + "/necesidades/10"))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(
                        withStatus(HttpStatus.valueOf(422))
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(
                                        "{\"error\":\"business_rule_violation\",\"message\":\""
                                                + mensaje
                                                + "\"}"));
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> client.actualizarNecesidad(10L, "Jabón", 50.0));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals(mensaje, error.getReason());
        server.verify();
    }

    @Test
    void catalogoLeeLaPaginaDeSubcategoriasIgnorandoMetadatosYLaOrdena() {
        server.expect(requestTo(BASE + "/subcategorias?size=500"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                        {"content":[
                          {"id":2,"nombre":"Jabón","categoriaId":20,"categoriaNombre":"Higiene","tipo":"SIMPLE","unidad":"UNIDADES"},
                          {"id":1,"nombre":"Arroz","categoriaId":10,"categoriaNombre":"Alimentos","tipo":"PERECEDERO","unidad":"KILOGRAMOS"}],
                         "page":{"size":500,"number":0,"totalElements":2,"totalPages":1}}
                        """,
                                MediaType.APPLICATION_JSON));

        var opciones = client.obtenerSubcategorias();

        assertEquals(2, opciones.size());
        assertEquals("Alimentos", opciones.getFirst().categoria());
        assertEquals("Arroz (kg)", opciones.getFirst().etiqueta());
        assertEquals("Jabón (unidades)", opciones.getLast().etiqueta());
        server.verify();
    }

    @Test
    void donacionesMapeanEstadoCantidadConUnidadYFechasSinDatosDeEntrega() {
        server.expect(requestTo(BASE + "/entidades-beneficiarias/3/donaciones"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                        [{"id":20,"descripcion":"Campaña de invierno","categoria":"Alimentos","subcategoria":"Arroz",
                          "estado":"EnTraslado","donante":"Ana Pérez","cantidad":12.5,"unidad":"KILOGRAMOS",
                          "fecha":"2026-08-30","fechaAsignacion":"2026-09-05T09:30:00"},
                         {"id":19,"descripcion":"Kit","categoria":"Higiene","subcategoria":"Jabón",
                          "estado":"Asignada","donante":"Panadería El Sol","cantidad":40.0,"unidad":"UNIDADES",
                          "fecha":"2026-08-20","fechaAsignacion":null}]
                        """,
                                MediaType.APPLICATION_JSON));

        var donaciones = client.obtenerDonacionesAsignadas(3L);

        var enCamino = donaciones.getFirst();
        assertEquals("Arroz", enCamino.nombreBien());
        assertEquals(EstadoDonacion.EN_CAMINO, enCamino.estado());
        assertEquals("En traslado", enCamino.estadoEtiqueta());
        assertEquals("12,5 kg", enCamino.cantidad());
        assertEquals("30/08/2026", enCamino.fechaDonacion());
        assertEquals("05/09/2026", enCamino.fechaAsignada());
        assertNull(enCamino.entregaId());
        assertFalse(enCamino.puedeConfirmar());
        assertEquals("40 unidades", donaciones.getLast().cantidad());
        assertEquals("", donaciones.getLast().fechaAsignada());
        server.verify();
    }

    @Test
    void lecturasDistinguenEntidadInexistenteDeFalloDelServicioYDeCuerpoAusente() {
        server.expect(requestTo(BASE + "/entidades-beneficiarias/99/necesidades"))
                .andRespond(withResourceNotFound());
        server.expect(requestTo(BASE + "/entidades-beneficiarias/3/donaciones"))
                .andRespond(withServerError());
        server.expect(requestTo(BASE + "/entidades-beneficiarias/3/necesidades"))
                .andRespond(withNoContent());

        assertEquals(
                HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class, () -> client.obtenerNecesidades(99L))
                        .getStatusCode());
        assertEquals(
                HttpStatus.BAD_GATEWAY,
                assertThrows(
                                ResponseStatusException.class,
                                () -> client.obtenerDonacionesAsignadas(3L))
                        .getStatusCode());
        assertEquals(
                HttpStatus.BAD_GATEWAY,
                assertThrows(ResponseStatusException.class, () -> client.obtenerNecesidades(3L))
                        .getStatusCode());
        server.verify();
    }

    @Test
    void seguimientoConsultaTrasladosYEventosDeLaEntidadConCursorOpcional() {
        server.expect(requestTo(BASE + "/entidades-beneficiarias/3/seguimiento"))
                .andRespond(
                        withSuccess(
                                """
                [{"id":20,"descripcion":"Arroz","entidadId":3,"entidadNombre":"Comedor Sur"}]
                """,
                                MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/entidades-beneficiarias/3/seguimiento/eventos"))
                .andRespond(
                        withSuccess(
                                """
                {"eventos":[{"id":100,"donacionSegmentadaId":20,"tipo":"INICIO",
                             "fecha":"2026-10-10T01:30:00Z","motivo":"Inicio de ruta"}],
                 "siguienteCursor":"abc","hayMas":true}
                """,
                                MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/entidades-beneficiarias/3/seguimiento/eventos?cursor=abc"))
                .andRespond(
                        withSuccess(
                                """
                        {"eventos":[],"siguienteCursor":null,"hayMas":false}
                        """,
                                MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/entidades-beneficiarias/3/seguimiento"))
                .andRespond(withServerError());

        assertEquals("Comedor Sur", client.obtenerTraslados(3L).getFirst().entidadNombre());
        var pagina = client.obtenerEventos(3L, null);
        assertEquals("INICIO", pagina.eventos().getFirst().tipo());
        assertTrue(pagina.hayMas());
        assertFalse(client.obtenerEventos(3L, "abc").hayMas());
        assertThrows(RestClientException.class, () -> client.obtenerTraslados(3L));
        server.verify();
    }

    private NecesidadFormDTO formulario(String tipo, String periodoTipo, Integer periodoCantidad) {
        NecesidadFormDTO form = new NecesidadFormDTO();
        form.setTipo(tipo);
        form.setSubcategoriaId(7L);
        form.setDescripcion(" Arroz para el comedor ");
        form.setCantidad(new java.math.BigDecimal("50"));
        form.setPeriodoTipo(periodoTipo);
        form.setPeriodoCantidad(periodoCantidad);
        return form;
    }
}
