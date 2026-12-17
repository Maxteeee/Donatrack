package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.ValidationException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Asignada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EnTraslado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Entregada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionEntidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository.EventoSeguimiento;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

class EntidadBeneficiariaPortalServiceTest {

    private final EntidadBeneficiariaRepository entidades =
            mock(EntidadBeneficiariaRepository.class);
    private final DonacionEntidadRepository donaciones = mock(DonacionEntidadRepository.class);
    private final EntidadBeneficiariaPortalService service =
            new EntidadBeneficiariaPortalService(
                    entidades, donaciones, "America/Argentina/Buenos_Aires");
    private final SubCategoria arroz =
            new SubCategoria(
                    "Arroz", new Categoria("Alimentos"), TipoBien.SIMPLE, UnidadMedida.KILOGRAMOS);

    @Test
    void necesidadesIncluyenCubiertasConProgresoTipoYPeriodoOrdenadasPorMasNueva() {
        EntidadBeneficiaria entidad = new EntidadBeneficiaria();
        entidad.setNecesidades(
                List.of(
                        necesidad(10L, TipoNecesidad.RECURRENTE, 40),
                        necesidad(11L, TipoNecesidad.EXTRAORDINARIA, 100)));
        when(entidades.buscarPorId(3L)).thenReturn(Optional.of(entidad));

        var respuesta = service.listarNecesidades(3L);

        assertEquals(List.of(11L, 10L), respuesta.stream().map(n -> n.id()).toList());
        var extraordinaria = respuesta.getFirst();
        assertTrue(extraordinaria.satisfecha());
        assertEquals(100, extraordinaria.cantidadRecibida());
        assertNull(extraordinaria.periodoTipo());
        var recurrente = respuesta.getLast();
        assertFalse(recurrente.satisfecha());
        assertEquals("Alimentos", recurrente.categoria());
        assertEquals("Arroz", recurrente.subcategoria());
        assertEquals(UnidadMedida.KILOGRAMOS, recurrente.unidad());
        assertEquals(100, recurrente.cantidadSolicitada());
        assertEquals(40, recurrente.cantidadRecibida());
        assertEquals(40, recurrente.cantidadAsignada());
        assertEquals(100, recurrente.cantidadObjetivoEtapa());
        assertEquals(LocalDate.of(2026, 1, 1), recurrente.fechaInicioEtapa());
        assertEquals(LocalDate.of(2026, 1, 8), recurrente.fechaFinEtapa());
        assertNull(extraordinaria.fechaFinEtapa());
        assertEquals(TipoPeriodo.SEMANA, recurrente.periodoTipo());
        assertEquals(1, recurrente.periodoCantidad());
    }

    @Test
    void distingueAsignadasDeRecibidasYElObjetivoActualDelConfigurado() {
        Necesidad necesidad = necesidad(10L, TipoNecesidad.RECURRENTE, 40);
        necesidad.setCantidadSolicitada(200);
        DonacionSegmentada pendiente = mock(DonacionSegmentada.class);
        when(pendiente.getCantidadTotal()).thenReturn(60.0);
        when(pendiente.getEstadoActual()).thenReturn(new Asignada());
        necesidad.nuevaDonacion(pendiente);
        EntidadBeneficiaria entidad = new EntidadBeneficiaria();
        entidad.setNecesidades(List.of(necesidad));
        when(entidades.buscarPorId(3L)).thenReturn(Optional.of(entidad));
        var respuesta = service.listarNecesidades(3L).getFirst();
        assertEquals(40, respuesta.cantidadRecibida());
        assertEquals(100, respuesta.cantidadAsignada());
        assertEquals(100, respuesta.cantidadObjetivoEtapa());
        assertEquals(200, respuesta.cantidadSolicitada());
        assertFalse(respuesta.satisfecha());
    }

    @Test
    void donacionesExponenDonanteCantidadYLaUltimaFechaDeAsignacion() {
        when(entidades.existsById(3L)).thenReturn(true);
        DonacionSegmentada donacion = donacion(20L, new EnTraslado());
        donacion.setHistorial(
                List.of(
                        new CambioEstado(
                                1L,
                                "Deposito",
                                "Asignada",
                                LocalDateTime.of(2026, 9, 1, 10, 0),
                                "primera"),
                        new CambioEstado(
                                2L,
                                "EntregaFallida",
                                "Asignada",
                                LocalDateTime.of(2026, 9, 5, 9, 30),
                                "reasignada"),
                        new CambioEstado(
                                3L,
                                "ListaParaEntregar",
                                "EnTraslado",
                                LocalDateTime.of(2026, 9, 6, 8, 0),
                                "ruta")));
        when(donaciones.buscarPorEntidad(3L)).thenReturn(List.of(donacion));

        var respuesta = service.listarDonaciones(3L).getFirst();

        assertEquals(20L, respuesta.id());
        assertEquals("Campaña de invierno", respuesta.descripcion());
        assertEquals("Alimentos", respuesta.categoria());
        assertEquals("Arroz", respuesta.subcategoria());
        assertEquals("EnTraslado", respuesta.estado());
        assertEquals("Ana Pérez", respuesta.donante());
        assertEquals(12.5, respuesta.cantidad());
        assertEquals(UnidadMedida.KILOGRAMOS, respuesta.unidad());
        assertEquals(LocalDate.of(2026, 8, 30), respuesta.fecha());
        assertEquals(LocalDateTime.of(2026, 9, 5, 9, 30), respuesta.fechaAsignacion());
    }

    @Test
    void trasladosSoloConsultanDonacionesEnTrasladoDeLaEntidad() {
        when(entidades.existsById(3L)).thenReturn(true);
        DonacionSegmentada enTraslado = donacion(20L, new EnTraslado());
        when(donaciones.buscarPorEntidadYEstado(eq(3L), any(EstadoDonacion.class)))
                .thenReturn(List.of(enTraslado));

        var segmento = service.obtenerTraslados(3L).getFirst();

        assertEquals(20L, segmento.id());
        assertEquals("Arroz", segmento.descripcion());
        assertEquals(3L, segmento.entidadId());
        assertEquals("Comedor Sur", segmento.entidadNombre());
        verify(donaciones).buscarPorEntidadYEstado(eq(3L), any(EnTraslado.class));
    }

    @Test
    void eventosTraducenTransicionesYPaginanConCursorReutilizable() {
        when(entidades.existsById(3L)).thenReturn(true);
        List<EventoSeguimiento> filas =
                new ArrayList<>(
                        LongStream.rangeClosed(1, 21)
                                .mapToObj(
                                        i ->
                                                evento(
                                                        100 - i,
                                                        "EnTraslado",
                                                        LocalDateTime.of(2026, 9, 6, 8, 0)
                                                                .minusMinutes(i)))
                                .toList());
        when(donaciones.buscarEventosSeguimiento(eq(3L), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(filas);

        var pagina = service.obtenerEventos(3L, null);

        assertEquals(20, pagina.eventos().size());
        assertTrue(pagina.hayMas());
        assertEquals("INICIO", pagina.eventos().getFirst().tipo());
        assertEquals("-03:00", pagina.eventos().getFirst().fecha().getOffset().getId());

        List<EventoSeguimiento> anteriores =
                List.of(
                        evento(70L, "Entregada", LocalDateTime.of(2026, 9, 5, 12, 0)),
                        evento(69L, "EntregaFallida", LocalDateTime.of(2026, 9, 4, 12, 0)));
        when(donaciones.buscarEventosSeguimiento(
                        eq(3L),
                        eq(LocalDateTime.of(2026, 9, 6, 7, 40)),
                        eq(80L),
                        any(Pageable.class)))
                .thenReturn(anteriores);

        var siguiente = service.obtenerEventos(3L, pagina.siguienteCursor());

        assertEquals(
                List.of("ENTREGADA", "NO_ENTREGADA"),
                siguiente.eventos().stream().map(e -> e.tipo()).toList());
        assertFalse(siguiente.hayMas());
        assertNull(siguiente.siguienteCursor());
    }

    @Test
    void cursorInvalidoEsErrorDeValidacionYNoConsulta() {
        when(entidades.existsById(3L)).thenReturn(true);
        assertThrows(
                ValidationException.class, () -> service.obtenerEventos(3L, "no-es-un-cursor"));
        verifyNoInteractions(donaciones);
    }

    @Test
    void entidadInexistenteNoConsultaDonaciones() {
        when(entidades.buscarPorId(99L)).thenReturn(Optional.empty());
        when(entidades.existsById(99L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> service.listarNecesidades(99L));
        assertThrows(NotFoundException.class, () -> service.listarDonaciones(99L));
        assertThrows(NotFoundException.class, () -> service.obtenerTraslados(99L));
        assertThrows(NotFoundException.class, () -> service.obtenerEventos(99L, null));
        verifyNoInteractions(donaciones);
    }

    private Necesidad necesidad(Long id, TipoNecesidad tipo, double recibida) {
        Necesidad necesidad =
                new Necesidad(
                        tipo,
                        tipo == TipoNecesidad.RECURRENTE
                                ? new Periodo(TipoPeriodo.SEMANA, 1)
                                : null,
                        "Arroz para el comedor",
                        arroz,
                        100,
                        LocalDate.of(2026, 1, 1));
        necesidad.setId(id);
        DonacionSegmentada recibidaDonacion = mock(DonacionSegmentada.class);
        when(recibidaDonacion.getCantidadTotal()).thenReturn(recibida);
        when(recibidaDonacion.getEstadoActual()).thenReturn(new Entregada());
        necesidad.nuevaDonacion(recibidaDonacion);
        return necesidad;
    }

    private DonacionSegmentada donacion(Long id, EstadoDonacion estado) {
        EntidadBeneficiaria entidad = new EntidadBeneficiaria();
        entidad.setId(3L);
        entidad.setRazonSocial("Comedor Sur");
        Donante donante = mock(Donante.class);
        when(donante.nombre()).thenReturn("Ana Pérez");
        DonacionCargada origen = mock(DonacionCargada.class);
        when(origen.getDescripcion()).thenReturn("Campaña de invierno");
        Bien bien = mock(Bien.class);
        when(bien.getCantidad()).thenReturn(12.5);

        DonacionSegmentada donacion = new DonacionSegmentada();
        donacion.setId(id);
        donacion.setSubCategoria(arroz);
        donacion.setDonante(donante);
        donacion.setDonacionOrigen(origen);
        donacion.setBienes(List.of(bien));
        donacion.setFecha(LocalDate.of(2026, 8, 30));
        donacion.setEstadoActual(estado);
        donacion.setEntidadAsignada(entidad);
        donacion.setHistorial(List.of());
        return donacion;
    }

    private EventoSeguimiento evento(long id, String estadoNuevo, LocalDateTime fecha) {
        EventoSeguimiento evento = mock(EventoSeguimiento.class);
        when(evento.getId()).thenReturn(id);
        when(evento.getDonacionSegmentadaId()).thenReturn(20L);
        when(evento.getEstadoNuevo()).thenReturn(estadoNuevo);
        when(evento.getFecha()).thenReturn(fecha);
        when(evento.getMotivo()).thenReturn("motivo");
        return evento;
    }
}
