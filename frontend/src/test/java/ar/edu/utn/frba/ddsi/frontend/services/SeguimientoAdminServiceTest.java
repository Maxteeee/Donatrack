package ar.edu.utn.frba.ddsi.frontend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient.DireccionEntrega;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient.DonacionEntrega;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient.EntidadEntrega;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient.EntregaCamion;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CamionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.Ubicacion;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

class SeguimientoAdminServiceTest {

    private final LogisticaRestClient logistica = mock(LogisticaRestClient.class);
    private final SeguimientoAdminService service = new SeguimientoAdminService(logistica);

    private static EntregaCamion entrega(
            long id, String camionId, String estado, long entidadId, long donacionId) {
        return new EntregaCamion(
                id,
                camionId,
                estado,
                new EntidadEntrega(
                        entidadId, new DireccionEntrega(-34.6, -58.4, "Calle " + entidadId)),
                List.of(new DonacionEntrega(donacionId, 3.0, 1.0, 0.01)));
    }

    private CamionDTO camion(String id, boolean enRuta) {
        return new CamionDTO(id, "PAT-" + id, 10.0, 2.0, 500.0, enRuta);
    }

    @Test
    void incluyeEnRutaSinEntregasConPlanificadasYConEntregadasYExcluyeDisponibles() {
        when(logistica.obtenerCamiones())
                .thenReturn(
                        List.of(
                                camion("a", true),
                                camion("b", true),
                                camion("c", true),
                                camion("d", true),
                                camion("libre", false),
                                camion("a", true)));
        when(logistica.obtenerEntregasPorCamion())
                .thenReturn(
                        Map.of(
                                "b", List.of(entrega(1, "b", "PLANIFICADA", 7, 10)),
                                "c", List.of(entrega(2, "c", "ENTREGADA", 7, 11)),
                                "d", List.of(entrega(3, "d", "EN_TRASLADO", 8, 12)),
                                "libre", List.of(entrega(4, "libre", "EN_TRASLADO", 9, 13))));
        when(logistica.obtenerUbicaciones()).thenReturn(List.of());
        var mapa = service.obtener();
        assertEquals(
                List.of("a", "b", "c", "d"), mapa.camiones().stream().map(c -> c.id()).toList());
        assertEquals(1, mapa.entregasActivas());
        assertEquals(List.of(), mapa.camiones().getFirst().donaciones());
        assertEquals(1, mapa.destinos().size());
        assertEquals(8L, mapa.destinos().getFirst().id());
    }

    @Test
    void conservaCamionYDonacionesAunqueElDestinoNoEsteIdentificado() {
        when(logistica.obtenerCamiones()).thenReturn(List.of(camion("c1", true)));
        var entrega =
                new EntregaCamion(
                        1L,
                        "c1",
                        "EN_TRASLADO",
                        null,
                        List.of(new DonacionEntrega(10L, 3.0, 1.0, 0.01)));
        when(logistica.obtenerEntregasPorCamion()).thenReturn(Map.of("c1", List.of(entrega)));
        when(logistica.obtenerUbicaciones()).thenReturn(List.of());
        var mapa = service.obtener();
        assertEquals(1, mapa.camiones().size());
        assertEquals(1, mapa.entregasActivas());
        assertEquals(List.of("Donación #10"), mapa.camiones().getFirst().donaciones());
        assertTrue(mapa.destinos().isEmpty());
        assertEquals(1, mapa.avisos().size());
    }

    @Test
    void fallaDeEntregasConservaFlotaYUbicaciones() {
        when(logistica.obtenerCamiones()).thenReturn(List.of(camion("c1", true)));
        when(logistica.obtenerEntregasPorCamion()).thenThrow(new RestClientException("offline"));
        when(logistica.obtenerUbicaciones())
                .thenReturn(List.of(new Ubicacion("c1", -34.5, -58.3, Instant.now())));
        var mapa = service.obtener();
        assertTrue(mapa.logisticaDisponible());
        assertEquals(1, mapa.camiones().size());
        assertEquals(-34.5, mapa.camiones().getFirst().latitud());
        assertEquals(1, mapa.avisos().size());
    }

    @Test
    void fallaDeUbicacionesConservaCamionesSinInventarPosiciones() {
        when(logistica.obtenerCamiones()).thenReturn(List.of(camion("c1", true)));
        when(logistica.obtenerEntregasPorCamion()).thenReturn(Map.of());
        when(logistica.obtenerUbicaciones()).thenThrow(new RestClientException("offline"));
        var mapa = service.obtener();
        assertTrue(mapa.logisticaDisponible());
        assertEquals(1, mapa.camiones().size());
        assertNull(mapa.camiones().getFirst().latitud());
        assertEquals(1, mapa.avisos().size());
    }

    @Test
    void usaLaPosicionMasRecienteIndependientementeDelOrdenDeLaRespuesta() {
        when(logistica.obtenerCamiones()).thenReturn(List.of(camion("c1", true)));
        when(logistica.obtenerEntregasPorCamion()).thenReturn(Map.of());
        var reciente = Instant.parse("2026-10-24T12:00:00Z");
        when(logistica.obtenerUbicaciones())
                .thenReturn(
                        List.of(
                                new Ubicacion("c1", -34.5, -58.3, reciente),
                                new Ubicacion("c1", -35.0, -59.0, reciente.minusSeconds(60))));
        assertEquals(-34.5, service.obtener().camiones().getFirst().latitud());
    }

    @Test
    void muestraSoloEntregasEnTrasladoAgrupadasPorCamionConSuUbicacion() {
        when(logistica.obtenerEntregasPorCamion())
                .thenReturn(
                        Map.of(
                                "c1",
                                        List.of(
                                                entrega(1, "c1", "EN_TRASLADO", 7, 10),
                                                entrega(2, "c1", "EN_TRASLADO", 8, 11),
                                                entrega(3, "c1", "ENTREGADA", 9, 12)),
                                "c2", List.of(entrega(4, "c2", "PLANIFICADA", 7, 13))));
        when(logistica.obtenerCamiones())
                .thenReturn(
                        List.of(
                                new CamionDTO("c1", "AA123BB", 10.0, 2.0, 500.0, true),
                                new CamionDTO("c2", "CC456DD", 10.0, 2.0, 500.0, false)));
        var posicion = Instant.parse("2026-10-14T12:00:00Z");
        when(logistica.obtenerUbicaciones())
                .thenReturn(List.of(new Ubicacion("c1", -34.5, -58.3, posicion)));

        var mapa = service.obtener();

        assertTrue(mapa.logisticaDisponible());
        assertEquals(2, mapa.entregasActivas());
        assertEquals(1, mapa.camiones().size());
        var camion = mapa.camiones().getFirst();
        assertEquals("AA123BB", camion.patente());
        assertEquals(List.of(7L, 8L), camion.entidadIds());
        assertEquals(List.of("Donación #10", "Donación #11"), camion.donaciones());
        assertEquals(-34.5, camion.latitud());
        assertEquals(2, mapa.destinos().size());
    }

    @Test
    void camionSinUbicacionSeListaSinCoordenadas() {
        when(logistica.obtenerEntregasPorCamion())
                .thenReturn(Map.of("c1", List.of(entrega(1, "c1", "EN_TRASLADO", 7, 10))));
        when(logistica.obtenerCamiones())
                .thenReturn(List.of(new CamionDTO("c1", "AA123BB", 10.0, 2.0, 500.0, true)));
        when(logistica.obtenerUbicaciones()).thenReturn(List.of());

        var camion = service.obtener().camiones().getFirst();

        assertNull(camion.latitud());
        assertNull(camion.longitud());
    }

    @Test
    void siLogisticaNoResponderInformaQueNoEstaDisponible() {
        when(logistica.obtenerCamiones()).thenThrow(new RestClientException("caído"));

        var mapa = service.obtener();

        assertFalse(mapa.logisticaDisponible());
        assertTrue(mapa.camiones().isEmpty());
        assertEquals(1, mapa.avisos().size());
    }
}
