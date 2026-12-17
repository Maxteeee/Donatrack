package ar.edu.utn.frba.ddsi.frontend.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EntregaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.MapaEntregasDTO.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class MapaEntregasServiceTest {
    private final DonacionesRestClient cliente = mock(DonacionesRestClient.class);
    private final MapaEntregasService servicio = new MapaEntregasService(cliente);

    private EntregaDTO entrega(
            String id, Long entidad, double latitud, double longitud, Long donacion) {
        return new EntregaDTO(
                id,
                "Entidad",
                "Dirección",
                List.of(),
                1,
                latitud,
                longitud,
                entidad,
                List.of(donacion));
    }

    @Test
    void agrupaPorEntidadYCoordenadasYConsultaIdsUnicosEnLote() {
        when(cliente.obtenerDetallesMapa(List.of(10L, 11L)))
                .thenReturn(
                        List.of(
                                new Donacion(
                                        10L,
                                        List.of(new Bien("Arroz", "Integral", 2.5, "KILOGRAMOS"))),
                                new Donacion(11L, List.of())));
        var resultado =
                servicio.construir(
                        List.of(
                                entrega("1", 7L, -34, -58, 10L),
                                entrega("2", 7L, -34, -58, 11L),
                                entrega("3", 8L, -34, -58, 10L),
                                entrega("4", 7L, -35, -58, 10L)),
                        true);
        assertEquals(3, resultado.destinos().size());
        assertEquals(2, resultado.destinos().getFirst().entregas().size());
        assertTrue(resultado.destinos().getFirst().entregas().getFirst().detalleDisponible());
        assertEquals(
                "KILOGRAMOS",
                resultado
                        .destinos()
                        .getFirst()
                        .entregas()
                        .getFirst()
                        .donaciones()
                        .getFirst()
                        .bienes()
                        .getFirst()
                        .unidad());
        verify(cliente).obtenerDetallesMapa(List.of(10L, 11L));
        verifyNoMoreInteractions(cliente);
    }

    @Test
    void omiteUbicacionesInvalidasYEntidadAusente() {
        var resultado =
                servicio.construir(
                        List.of(
                                entrega("1", null, -34, -58, 10L),
                                entrega("2", 7L, Double.NaN, -58, 10L),
                                entrega("3", 7L, 91, -58, 10L),
                                entrega("4", 7L, -34, 181, 10L)),
                        true);
        assertEquals(4, resultado.sinUbicacion());
        assertTrue(resultado.destinos().isEmpty());
    }

    @Test
    void conservaResumenSiFallaDonacionesOSiFaltaUnDetalle() {
        when(cliente.obtenerDetallesMapa(List.of(10L)))
                .thenThrow(new IllegalStateException("offline"));
        var resultado = servicio.construir(List.of(entrega("1", 7L, -34, -58, 10L)), true);
        assertEquals(1, resultado.destinos().size());
        assertFalse(resultado.destinos().getFirst().entregas().getFirst().detalleDisponible());
        doReturn(List.of()).when(cliente).obtenerDetallesMapa(List.of(10L));
        assertFalse(
                servicio.construir(List.of(entrega("1", 7L, -34, -58, 10L)), true)
                        .destinos()
                        .getFirst()
                        .entregas()
                        .getFirst()
                        .detalleDisponible());
    }

    @Test
    void distingueVacioDeErrorSinConsultarDonaciones() {
        assertTrue(servicio.construir(List.of(), true).disponible());
        assertFalse(servicio.construir(List.of(), false).disponible());
        verifyNoInteractions(cliente);
    }
}
