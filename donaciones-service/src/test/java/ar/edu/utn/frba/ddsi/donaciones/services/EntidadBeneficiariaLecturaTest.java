package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.*;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria.*;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Entregada;
import ar.edu.utn.frba.ddsi.donaciones.repositories.*;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.AutenticacionPort;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.GeocodingPort;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class EntidadBeneficiariaLecturaTest {

    private final EntidadBeneficiariaRepository entidades =
            mock(EntidadBeneficiariaRepository.class);
    private final DonacionSegmentadaRepository segmentos = mock(DonacionSegmentadaRepository.class);
    private EntidadBeneficiariaService service;

    @BeforeEach
    void preparar() {
        service =
                new EntidadBeneficiariaService(
                        entidades,
                        mock(EntidadBeneficiariaMapper.class),
                        mock(DireccionMapper.class),
                        mock(MedioDeContactoMapper.class),
                        mock(RepresentanteMapper.class),
                        mock(NotificacionesPort.class),
                        segmentos,
                        new EntidadBeneficiariaNecesidadesMapper(),
                        mock(GeocodingPort.class),
                        new ActivadorUsuarios(mock(AutenticacionPort.class)));
    }

    @ParameterizedTest
    @EnumSource(TipoNecesidad.class)
    void actividadDependeDeLaCantidadDeLaEtapaActualParaAmbosTipos(TipoNecesidad tipo) {
        EntidadBeneficiaria entidad = entidad(1L);
        Necesidad insuficiente = necesidad(10L, tipo, 99);
        Necesidad exacta = necesidad(11L, tipo, 100);
        Necesidad excedida = necesidad(12L, tipo, 101);
        entidad.setNecesidades(List.of(insuficiente, exacta, excedida));
        when(entidades.buscarPorId(1L)).thenReturn(Optional.of(entidad));
        when(segmentos.contarEntregadasPorEntidades(List.of(1L))).thenReturn(List.of());

        var respuesta = service.buscarConNecesidadesActivas(1L);

        assertEquals(
                List.of(10L), respuesta.necesidadesActivas().stream().map(n -> n.id()).toList());
        assertEquals("Alimentos", respuesta.necesidadesActivas().getFirst().categoria());
        assertEquals("Arroz", respuesta.necesidadesActivas().getFirst().subcategoria());
        assertEquals(0L, respuesta.donacionesTotales());
    }

    @Test
    void recurrentePuedeVolverAEstarActivaAunqueLaEtapaAnteriorSeSatisfizo() {
        EntidadBeneficiaria entidad = entidad(1L);
        Necesidad recurrente = necesidad(10L, TipoNecesidad.RECURRENTE, 101);
        recurrente.crearNuevaEtapa();
        entidad.setNecesidades(List.of(recurrente));
        when(entidades.buscarPorId(1L)).thenReturn(Optional.of(entidad));
        when(segmentos.contarEntregadasPorEntidades(List.of(1L))).thenReturn(List.of());

        assertEquals(1, service.buscarConNecesidadesActivas(1L).necesidadesActivas().size());
    }

    @Test
    void listadoConservaEntidadesSinNecesidadesYCombinaTotalesEnUnaConsulta() {
        EntidadBeneficiaria primera = entidad(1L);
        primera.setNecesidades(List.of(necesidad(10L, TipoNecesidad.EXTRAORDINARIA, 0)));
        EntidadBeneficiaria segunda = entidad(2L);
        when(entidades.obtenerTodas()).thenReturn(List.of(primera, segunda));
        var total = mock(DonacionSegmentadaRepository.TotalEntregadoPorEntidad.class);
        when(total.getEntidadId()).thenReturn(1L);
        when(total.getTotal()).thenReturn(3_000_000_000L);
        when(segmentos.contarEntregadasPorEntidades(List.of(1L, 2L))).thenReturn(List.of(total));

        var respuesta = service.listarConNecesidadesActivas();

        assertEquals(2, respuesta.size());
        assertEquals(3_000_000_000L, respuesta.getFirst().donacionesTotales());
        assertEquals(0L, respuesta.getLast().donacionesTotales());
        assertTrue(respuesta.getLast().necesidadesActivas().isEmpty());
        verify(segmentos, times(1)).contarEntregadasPorEntidades(List.of(1L, 2L));
    }

    @Test
    void listadoVacioNoEjecutaConsultaConIdsVacios() {
        when(entidades.obtenerTodas()).thenReturn(List.of());
        assertTrue(service.listarConNecesidadesActivas().isEmpty());
        verifyNoInteractions(segmentos);
    }

    @Test
    void detalleInexistenteNoConsultaTotales() {
        when(entidades.buscarPorId(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.buscarConNecesidadesActivas(99L));
        verifyNoInteractions(segmentos);
    }

    private EntidadBeneficiaria entidad(Long id) {
        EntidadBeneficiaria entidad = new EntidadBeneficiaria();
        entidad.setId(id);
        entidad.setRazonSocial("Entidad " + id);
        entidad.setNecesidades(List.of());
        return entidad;
    }

    private Necesidad necesidad(Long id, TipoNecesidad tipo, double recibida) {
        SubCategoria subcategoria =
                new SubCategoria(
                        "Arroz",
                        new Categoria("Alimentos"),
                        TipoBien.SIMPLE,
                        UnidadMedida.KILOGRAMOS);
        Necesidad necesidad =
                new Necesidad(
                        tipo,
                        tipo == TipoNecesidad.RECURRENTE
                                ? new Periodo(TipoPeriodo.SEMANA, 1)
                                : null,
                        "Arroz para el comedor",
                        subcategoria,
                        100,
                        LocalDate.of(2024, 1, 1));
        necesidad.setId(id);
        if (recibida > 0) {
            DonacionSegmentada donacion = mock(DonacionSegmentada.class);
            when(donacion.getCantidadTotal()).thenReturn(recibida);
            when(donacion.getEstadoActual()).thenReturn(new Entregada());
            necesidad.nuevaDonacion(donacion);
        }
        return necesidad;
    }
}
