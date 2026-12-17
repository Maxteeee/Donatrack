package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.NotificacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.SeguimientoRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.*;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.frontend.services.PerfilActualService;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class SeguimientoPageTest {
    @Autowired WebApplicationContext context;
    @MockitoBean AuthRestClient auth;
    @MockitoBean SeguimientoRestClient client;
    @MockitoBean NotificacionesRestClient notificacionesClient;
    @MockitoBean PerfilActualService perfilActualService;
    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        when(auth.obtenerUsuarioActual())
                .thenReturn(
                        new UsuarioDTO(
                                1L,
                                "Juan",
                                "Donante",
                                "donante@ejemplo.com",
                                RolUsuario.DONANTE_HUMANO,
                                null));
        // El id de la cuenta (1) no es el id del donante: el perfil se resuelve aparte.
        when(perfilActualService.donanteActualId()).thenReturn(Optional.of(1L));
        when(notificacionesClient.obtenerNotificacionesPorDonante(1L)).thenReturn(List.of());
        when(client.obtenerTraslados(1L))
                .thenReturn(
                        List.of(
                                new Segmento(10L, "Jabón", 2L, "Comedor"),
                                new Segmento(11L, "Arroz", 2L, "Comedor"),
                                new Segmento(12L, "Abrigos", 3L, "Escuela")));
        when(client.obtenerEventos(1L, null))
                .thenReturn(
                        new PaginaEventos(
                                List.of(
                                        new Evento(
                                                100L,
                                                10L,
                                                "ENTREGADA",
                                                OffsetDateTime.parse("2026-10-10T01:00:00Z"),
                                                "Recepción")),
                                "cursor",
                                true));
        when(client.obtenerEntregas(List.of(10L, 11L, 12L)))
                .thenReturn(
                        new Logistica(
                                List.of(
                                        entrega(1L, List.of(10L), 2L, "truck-a"),
                                        entrega(2L, List.of(11L), 2L, "truck-a"),
                                        entrega(3L, List.of(12L), 3L, "truck-b")),
                                List.of()));
    }

    @Test
    void renderizaDatosYHoraArgentinaSinMocksYLosRecursosSoloEnElMapa() throws Exception {
        mvc.perform(get("/donante/mapa-seguimiento"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("09/10/2026 22:00")))
                .andExpect(content().string(containsString("Entrega confirmada")))
                .andExpect(content().string(containsString("/js/mapa-seguimiento.js")))
                .andExpect(content().string(containsString("truck-a")))
                .andExpect(content().string(not(containsString("Salida desde el almacén"))))
                .andExpect(content().string(not(containsString("Próximamente"))));
        mvc.perform(get("/donante/notificaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("leaflet.js"))));
    }

    @Test
    void agrupaCamionesDestinosYNoConsultaHistorialMientrasSeNaveganPaginasAnteriores()
            throws Exception {
        mvc.perform(get("/donante/mapa-seguimiento/datos").param("incluirEventos", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camiones.length()").value(2))
                .andExpect(jsonPath("$.destinos.length()").value(2))
                .andExpect(jsonPath("$.entregasActivas").value(3))
                .andExpect(jsonPath("$.camiones[0].donaciones.length()").value(2))
                .andExpect(
                        jsonPath("$.camiones[0].ultimaActualizacion").value("2026-10-10T01:00:00Z"))
                .andExpect(jsonPath("$.historial").isEmpty());
        verify(client, never()).obtenerEventos(anyLong(), any());
    }

    @Test
    void conservaHistorialCuandoLogisticaFallaYNoInformaAusenciaComoExito() throws Exception {
        when(client.obtenerEntregas(anyList())).thenThrow(new RestClientException("Offline"));
        mvc.perform(get("/donante/mapa-seguimiento/datos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logisticaDisponible").value(false))
                .andExpect(jsonPath("$.avisos[0]").value(containsString("Logística")))
                .andExpect(jsonPath("$.historial.eventos[0].hora").value("09/10/2026 22:00"));
        when(client.obtenerTraslados(1L)).thenThrow(new RestClientException("Offline"));
        mvc.perform(get("/donante/mapa-seguimiento/datos")).andExpect(status().isBadGateway());
        mvc.perform(get("/donante/mapa-seguimiento"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No se pudo consultar el seguimiento")));
    }

    @Test
    void sinTrasladosNoConsultaLogisticaPeroConservaEventosAnteriores() throws Exception {
        when(client.obtenerTraslados(1L)).thenReturn(List.of());
        mvc.perform(get("/donante/mapa-seguimiento/datos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camiones").isEmpty())
                .andExpect(jsonPath("$.historial.eventos.length()").value(1));
        verify(client, never()).obtenerEntregas(anyList());
    }

    @Test
    void paginaAnteriorUsaElDonanteDelPerfilYNoElIdEnviadoPorNavegador() throws Exception {
        when(client.obtenerEventos(1L, "anterior"))
                .thenReturn(new PaginaEventos(List.of(), null, false));
        mvc.perform(
                        get("/donante/mapa-seguimiento/eventos")
                                .param("cursor", "anterior")
                                .param("donanteId", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hayMas").value(false));
        verify(client).obtenerEventos(1L, "anterior");
    }

    @Test
    void usuarioSinPerfilDeDonanteVeElAvisoEnLaPaginaYLosEndpointsResponden404() throws Exception {
        when(perfilActualService.donanteActualId()).thenReturn(Optional.empty());

        mvc.perform(get("/donante/mapa-seguimiento"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No se encontró tu perfil de donante")));
        mvc.perform(get("/donante/mapa-seguimiento/datos")).andExpect(status().isNotFound());
        mvc.perform(get("/donante/mapa-seguimiento/eventos")).andExpect(status().isNotFound());

        verify(client, never()).obtenerTraslados(anyLong());
        verify(client, never()).obtenerEventos(anyLong(), any());
    }

    private Entrega entrega(Long id, List<Long> ids, Long entidadId, String camion) {
        return new Entrega(
                id,
                ids,
                entidadId,
                "Calle",
                -34.6,
                -58.4,
                camion,
                "AA123BB",
                "route-" + camion,
                new Ubicacion(camion, -34.61, -58.41, Instant.parse("2026-10-10T01:00:00Z")));
    }
}
