package ar.edu.utn.frba.ddsi.logisticaservice.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.*;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.*;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.inMemory.EntregaMemoryRepositoryInMemory;
import java.util.*;
import org.junit.jupiter.api.Test;

class SeguimientoServiceTest {
    private final EntregaMemoryRepositoryInMemory entregas = new EntregaMemoryRepositoryInMemory();
    private final CamionRepository camiones = mock(CamionRepository.class);
    private final RutaRepository rutas = mock(RutaRepository.class);
    private final UbicacionRepository ubicaciones = mock(UbicacionRepository.class);
    private final SeguimientoService servicio =
            new SeguimientoService(entregas, camiones, rutas, ubicaciones);

    @Test
    void mantieneCamionHastaUltimaEntregaPropiaYSinGpsNoPierdeActividad() {
        Entrega primera = entrega(1L, "truck", 10L, 99L);
        Entrega segunda = entrega(2L, "truck", 11L);
        habilitarCamion("truck", 1L, 2L);
        var resultado = servicio.obtener(List.of(10L, 11L));
        assertEquals(2, resultado.entregas().size());
        assertEquals(List.of(10L), resultado.entregas().getFirst().donacionIds());
        assertNull(resultado.entregas().getFirst().ubicacion());
        verify(ubicaciones).findByCamionId("truck");
        primera.marcarComoEntregada();
        entregas.guardar(primera);
        assertEquals(1, servicio.obtener(List.of(10L, 11L)).entregas().size());
        segunda.marcarComoNoRecibida();
        entregas.guardar(segunda);
        assertTrue(servicio.obtener(List.of(10L, 11L)).entregas().isEmpty());
    }

    @Test
    void rutaActualAusenteODeOtraEntregaNoMantieneMarcadorPorTenerCamionId() {
        entrega(1L, "truck", 10L);
        Camion camion = habilitarCamion("truck", 2L);
        assertTrue(servicio.obtener(List.of(10L)).entregas().isEmpty());
        camion.setRutaActualId(null);
        assertTrue(servicio.obtener(List.of(10L)).entregas().isEmpty());
    }

    @Test
    void segmentoAmbiguoSeOmiteSinEliminarDonacionesValidasDelCamion() {
        entrega(1L, "truck-a", 10L, 11L);
        entrega(2L, "truck-b", 10L);
        habilitarCamion("truck-a", 1L);
        habilitarCamion("truck-b", 2L);
        var resultado = servicio.obtener(List.of(10L, 11L));
        assertEquals(1, resultado.entregas().size());
        assertEquals(List.of(11L), resultado.entregas().getFirst().donacionIds());
        assertFalse(resultado.avisos().isEmpty());
    }

    private Camion habilitarCamion(String id, Long... entregaIds) {
        Camion camion = new Camion();
        camion.setId(id);
        camion.setPatente("AA123BB");
        camion.setRutaActualId("route-" + id);
        Ruta ruta = new Ruta();
        ruta.setId(camion.getRutaActualId());
        ruta.setCamionId(id);
        ruta.setParadas(
                Arrays.stream(entregaIds)
                        .map(
                                entregaId -> {
                                    Parada p = new Parada();
                                    p.setEntregaId(entregaId);
                                    return p;
                                })
                        .toList());
        when(camiones.findById(id)).thenReturn(Optional.of(camion));
        when(rutas.buscarPorId(ruta.getId())).thenReturn(Optional.of(ruta));
        when(ubicaciones.findByCamionId(id)).thenReturn(Optional.empty());
        return camion;
    }

    private Entrega entrega(Long id, String camionId, Long... ids) {
        Entrega entrega =
                new Entrega(
                        new EntidadBeneficiaria(1L, new Direccion(-34.6, -58.4, "Calle")),
                        Arrays.stream(ids)
                                .map(
                                        donacionId -> {
                                            Donacion d = new Donacion();
                                            d.setDonacionId(donacionId);
                                            return d;
                                        })
                                .toList());
        entrega.setId(id);
        entrega.setCamionId(camionId);
        entrega.setEstado(EstadoEntrega.EN_TRASLADO);
        entregas.guardar(entrega);
        return entrega;
    }
}
