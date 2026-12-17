package ar.edu.utn.frba.ddsi.frontend.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.frontend.integration.EntidadRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.SeguimientoRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.*;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

class SeguimientoEntidadServiceTest {
    private final EntidadRestClient donaciones = mock(EntidadRestClient.class);
    private final SeguimientoRestClient logistica = mock(SeguimientoRestClient.class);
    private final SeguimientoEntidadService service =
            new SeguimientoEntidadService(donaciones, logistica);

    @Test
    void agrupaPorCamionLasEntregasQueVienenHaciaLaEntidadYLaMarcaComoUnicoDestino() {
        when(donaciones.obtenerTraslados(3L))
                .thenReturn(
                        List.of(
                                new Segmento(20L, "Arroz", 3L, "Comedor Sur"),
                                new Segmento(21L, "Jabón", 3L, "Comedor Sur")));
        when(donaciones.obtenerEventos(3L, null))
                .thenReturn(
                        new PaginaEventos(
                                List.of(
                                        new Evento(
                                                100L,
                                                20L,
                                                "INICIO",
                                                OffsetDateTime.parse("2026-10-10T01:30:00Z"),
                                                "Inicio de ruta")),
                                null,
                                false));
        when(logistica.obtenerEntregas(List.of(20L, 21L)))
                .thenReturn(
                        new Logistica(
                                List.of(
                                        entrega(1L, List.of(20L), 3L, "truck-a"),
                                        entrega(2L, List.of(21L, 99L), 3L, "truck-a"),
                                        entrega(5L, List.of(20L), 8L, "truck-b")),
                                List.of()));

        var mapa = service.obtener(3L, true);

        assertTrue(mapa.logisticaDisponible());
        assertEquals(2, mapa.entregasActivas());
        assertEquals(1, mapa.camiones().size());
        var camion = mapa.camiones().getFirst();
        assertEquals("truck-a", camion.id());
        assertEquals(List.of("Donación #20: Arroz", "Donación #21: Jabón"), camion.donaciones());
        assertEquals(List.of(3L), camion.entidadIds());
        assertEquals(-34.60, camion.latitud());
        assertEquals(1, mapa.destinos().size());
        assertEquals("Comedor Sur", mapa.destinos().getFirst().nombre());
        assertEquals(3L, mapa.destinos().getFirst().id());
        assertTrue(mapa.avisos().stream().anyMatch(aviso -> aviso.contains("entrega 5")));
        assertEquals("09/10/2026 22:30", mapa.historial().eventos().getFirst().getHora());
        assertEquals(
                "Donación #20 — Salió hacia tu organización. Inicio de ruta",
                mapa.historial().eventos().getFirst().getDescripcion());
    }

    @Test
    void sinTrasladosNoConsultaLogisticaYNoHayDestinos() {
        when(donaciones.obtenerTraslados(3L)).thenReturn(List.of());

        var mapa = service.obtener(3L, false);

        assertTrue(mapa.logisticaDisponible());
        assertEquals(0, mapa.entregasActivas());
        assertTrue(mapa.destinos().isEmpty());
        assertNull(mapa.historial());
        verifyNoInteractions(logistica);
        verify(donaciones, never()).obtenerEventos(any(), any());
    }

    @Test
    void logisticaCaidaConservaElHistorialYLoInforma() {
        when(donaciones.obtenerTraslados(3L))
                .thenReturn(List.of(new Segmento(20L, "Arroz", 3L, "Comedor Sur")));
        when(donaciones.obtenerEventos(3L, null))
                .thenReturn(new PaginaEventos(List.of(), null, false));
        when(logistica.obtenerEntregas(List.of(20L)))
                .thenThrow(new ResourceAccessException("timeout"));

        var mapa = service.obtener(3L, true);

        assertFalse(mapa.logisticaDisponible());
        assertNotNull(mapa.historial());
        assertTrue(mapa.avisos().getFirst().contains("Logística"));
    }

    @Test
    void erroresDeDonacionesSeTraducenSegunSuCausa() {
        when(donaciones.obtenerTraslados(99L))
                .thenThrow(
                        HttpClientErrorException.create(
                                HttpStatus.NOT_FOUND, "Not Found", null, null, null));
        when(donaciones.obtenerEventos(3L, "roto"))
                .thenThrow(
                        HttpClientErrorException.create(
                                HttpStatus.BAD_REQUEST, "Bad Request", null, null, null));
        when(donaciones.obtenerTraslados(3L)).thenThrow(new ResourceAccessException("timeout"));

        assertEquals(
                HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class, () -> service.obtener(99L, true))
                        .getStatusCode());
        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(
                                ResponseStatusException.class,
                                () -> service.obtenerEventos(3L, "roto"))
                        .getStatusCode());
        assertEquals(
                HttpStatus.BAD_GATEWAY,
                assertThrows(ResponseStatusException.class, () -> service.obtener(3L, true))
                        .getStatusCode());
    }

    private Entrega entrega(Long id, List<Long> donacionIds, Long entidadId, String camionId) {
        return new Entrega(
                id,
                donacionIds,
                entidadId,
                "Av. Siempreviva 742",
                -34.61,
                -58.38,
                camionId,
                "AA123BB",
                "ruta-" + camionId,
                new Ubicacion(camionId, -34.60, -58.40, Instant.parse("2026-10-10T01:35:00Z")));
    }
}
