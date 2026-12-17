package ar.edu.utn.frba.ddsi.logisticaservice.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Donacion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Entrega;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.EntregaRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

class EntregasEntidadServiceTest {
    private final EntregaRepository entregas = mock(EntregaRepository.class);
    private final EntregasEntidadService servicio = new EntregasEntidadService(entregas);

    @Test
    void devuelveSoloLasEntregasDeLaEntidadConSusDonacionesEstadoYFotos() {
        Entrega entregada = entrega(2L, 3L, EstadoEntrega.ENTREGADA, 21L);
        entregada.agregarFoto("/uploads/entregas/a.jpg");
        when(entregas.obtenerTodas())
                .thenReturn(
                        List.of(
                                entregada,
                                entrega(1L, 3L, EstadoEntrega.EN_TRASLADO, 10L, 11L),
                                entrega(5L, 8L, EstadoEntrega.EN_TRASLADO, 30L)));

        var resultado = servicio.obtenerPorEntidad(3L);

        assertEquals(List.of(1L, 2L), resultado.stream().map(e -> e.id()).toList());
        assertEquals("EN_TRASLADO", resultado.getFirst().estado());
        assertEquals(List.of(10L, 11L), resultado.getFirst().donacionIds());
        assertTrue(resultado.getFirst().fotos().isEmpty());
        assertEquals("ENTREGADA", resultado.getLast().estado());
        assertEquals(List.of("/uploads/entregas/a.jpg"), resultado.getLast().fotos());
    }

    @Test
    void entidadSinEntregasDevuelveListaVacia() {
        when(entregas.obtenerTodas())
                .thenReturn(List.of(entrega(5L, 8L, EstadoEntrega.PENDIENTE, 30L)));
        assertTrue(servicio.obtenerPorEntidad(3L).isEmpty());
    }

    @Test
    void toleraEntregasGuardadasSinEntidadNiFotos() {
        Entrega incompleta = new Entrega();
        incompleta.setId(9L);
        Entrega sinFotos = entrega(1L, 3L, EstadoEntrega.PLANIFICADA, 10L);
        sinFotos.setFotos(null);
        when(entregas.obtenerTodas()).thenReturn(List.of(incompleta, sinFotos));

        var resultado = servicio.obtenerPorEntidad(3L);

        assertEquals(1, resultado.size());
        assertTrue(resultado.getFirst().fotos().isEmpty());
    }

    private Entrega entrega(Long id, Long entidadId, EstadoEntrega estado, Long... donacionIds) {
        EntidadBeneficiaria entidad = new EntidadBeneficiaria(entidadId, null);
        List<Donacion> donaciones =
                java.util.Arrays.stream(donacionIds)
                        .map(donacionId -> new Donacion(donacionId, entidad, 1.0, 1.0, 1.0))
                        .toList();
        Entrega entrega = new Entrega(entidad, donaciones);
        entrega.setId(id);
        entrega.setEstado(estado);
        return entrega;
    }
}
