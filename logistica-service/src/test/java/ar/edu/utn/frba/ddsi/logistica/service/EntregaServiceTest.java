package ar.edu.utn.frba.ddsi.logistica.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.RouteResultDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.StopDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.DonacionAsignadaDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.EntidadBeneficiariaDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.EntregaEntregadaDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.BusinessRuleException;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.NotFoundException;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.*;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.services.EntregaService;
import ar.edu.utn.frba.ddsi.logisticaservice.services.NotificacionService;
import ar.edu.utn.frba.ddsi.logisticaservice.services.ports.DonacionesPort;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;

public class EntregaServiceTest {

    private final DonacionesPort donacionesPort = mock(DonacionesPort.class);
    private final EntregaRepository entregaRepository = mock(EntregaRepository.class);
    private final NotificacionService notificacionService = mock(NotificacionService.class);
    private final EntregaService entregaService =
            new EntregaService(donacionesPort, entregaRepository, notificacionService);

    Entrega entrega = mock(Entrega.class);

    @Test
    void crearEntregas_ConsolidaPendientesDuplicadasDeLaMismaEntidad() {
        Entrega primera = crearEntrega(38L, 38L, EstadoEntrega.PENDIENTE);
        Entrega duplicada = crearEntrega(74L, 74L, EstadoEntrega.PENDIENTE);
        when(entregaRepository.obtenerPorEstado(EstadoEntrega.PENDIENTE))
                .thenReturn(List.of(primera, duplicada));
        when(donacionesPort.obtenerDonacionesAsignadas())
                .thenReturn(List.of(crearDonacionDTO(38L, 1L), crearDonacionDTO(74L, 1L)));

        entregaService.crearEntregasDesdeDonacionesAsignadas();

        assertEquals(
                List.of(38L, 74L),
                primera.getDonaciones().stream().map(Donacion::getDonacionId).toList());
        verify(entregaRepository).guardar(primera);
        verify(entregaRepository).eliminarPorId(74L);
        verify(entregaRepository, never()).guardar(duplicada);
    }

    @Test
    void planificarRutaActualizaCadaDonacionUnaVez() {
        Entrega primera = crearEntrega(38L, 74L, EstadoEntrega.PENDIENTE);
        Entrega segunda = crearEntrega(74L, 74L, EstadoEntrega.PENDIENTE);
        when(entregaRepository.buscarPorId(38L)).thenReturn(Optional.of(primera));
        when(entregaRepository.buscarPorId(74L)).thenReturn(Optional.of(segunda));
        RouteResultDTO ruta =
                new RouteResultDTO(
                        "camion",
                        "ruta",
                        null,
                        null,
                        1.0,
                        10,
                        List.of(new StopDTO(1, 38L, null), new StopDTO(2, 74L, null)));

        entregaService.marcarEntregasComoPlanificadas(ruta);

        verify(donacionesPort)
                .cambiarEstadoEnMasa(
                        eq(List.of(74L)),
                        eq("PLANIFICAR_ENTREGA"),
                        anyString(),
                        isNull(),
                        isNull());
        assertEquals(EstadoEntrega.PLANIFICADA, primera.getEstado());
        assertEquals(EstadoEntrega.PLANIFICADA, segunda.getEstado());
    }

    @Test
    void planificarRuta_SiDonacionesFalla_NoModificaEntregas() {
        Entrega primera = crearEntrega(11L, 11L, EstadoEntrega.PENDIENTE);
        when(entregaRepository.buscarPorId(11L)).thenReturn(Optional.of(primera));
        doThrow(new IllegalStateException("No se pudo sincronizar"))
                .when(donacionesPort)
                .cambiarEstadoEnMasa(anyList(), anyString(), anyString(), isNull(), isNull());
        RouteResultDTO ruta =
                new RouteResultDTO(
                        "camion", "ruta", null, null, 1.0, 10, List.of(new StopDTO(1, 11L, null)));

        assertThrows(
                IllegalStateException.class,
                () -> entregaService.marcarEntregasComoPlanificadas(ruta));

        assertEquals(EstadoEntrega.PENDIENTE, primera.getEstado());
        assertNull(primera.getCamionId());
        verify(entregaRepository, never()).guardar(any());
    }

    @Test
    void crearEntregas_CreaUnaEntregaPorCadaEntidadDistinta() {
        when(entregaRepository.obtenerTodas()).thenReturn(List.of());

        when(donacionesPort.obtenerDonacionesAsignadas())
                .thenReturn(List.of(crearDonacionDTO(1L, 100L), crearDonacionDTO(2L, 200L)));

        entregaService.crearEntregasDesdeDonacionesAsignadas();

        verify(entregaRepository, times(2)).guardar(any(Entrega.class));
    }

    @Test
    void crearEntregas_AgrupaDonacionesDeLaMismaEntidad() {
        when(entregaRepository.obtenerTodas()).thenReturn(List.of());

        when(donacionesPort.obtenerDonacionesAsignadas())
                .thenReturn(List.of(crearDonacionDTO(1L, 100L), crearDonacionDTO(2L, 100L)));

        entregaService.crearEntregasDesdeDonacionesAsignadas();

        verify(entregaRepository, times(1)).guardar(any(Entrega.class));
    }

    @Test
    void crearEntregas_YaExistenEntregas_NoVuelveACrear() {
        when(donacionesPort.obtenerDonacionesAsignadas()).thenReturn(List.of());
        entregaService.crearEntregasDesdeDonacionesAsignadas();
        verify(entregaRepository, never()).guardar(any());
    }

    @Test
    void crearEntregas_SinDonaciones_NoCreaNada() {
        when(entregaRepository.obtenerTodas()).thenReturn(List.of());
        when(donacionesPort.obtenerDonacionesAsignadas()).thenReturn(List.of());

        entregaService.crearEntregasDesdeDonacionesAsignadas();

        verify(entregaRepository, never()).guardar(any());
    }

    @Test
    void buscarPorId_Inexistente_LanzaExcepcion() {
        when(entregaRepository.buscarPorId(123L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> entregaService.buscarPorId(123L));
    }

    @Test
    void obtenerEntregadas_BuscaSoloLasConfirmadasYLasMapeaParaLaLanding() {
        Entrega entregada = crearEntrega(1L, 10L, EstadoEntrega.ENTREGADA);
        when(entregaRepository.obtenerPorEstado(EstadoEntrega.ENTREGADA))
                .thenReturn(List.of(entregada));

        List<EntregaEntregadaDTO> resultado = entregaService.obtenerEntregadas();

        assertEquals(1, resultado.size());
        EntregaEntregadaDTO dto = resultado.getFirst();
        assertEquals(1L, dto.id());
        assertEquals(1L, dto.entidadId());
        assertEquals("Calle", dto.direccion());
        assertEquals(-34.0, dto.latitud());
        assertEquals(-58.0, dto.longitud());
        assertEquals(List.of(), dto.fotos());
        assertEquals(1, dto.cantidadDonaciones());
        assertEquals(List.of(10L), dto.donacionIds());
        verify(entregaRepository).obtenerPorEstado(EstadoEntrega.ENTREGADA);
    }

    @Test
    void eliminarPorId_Existente_EliminaEntrega() {
        when(entregaRepository.buscarPorId(123L)).thenReturn(Optional.of(entrega));

        entregaService.eliminarPorId(123L);

        verify(entregaRepository).eliminarPorId(123L);
    }

    @Test
    void eliminarPorId_Inexistente_LanzaExcepcion() {
        when(entregaRepository.buscarPorId(123L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> entregaService.eliminarPorId(123L));
        verify(entregaRepository, never()).eliminarPorId(any());
    }

    @Test
    void reportarNoRecibida_CuandoEstadoEsEnTraslado_EntoncesCambiaEstadoYNotificaDonaciones() {
        // Arrange
        Long entregaId = 1L;
        Donacion d1 = new Donacion();
        d1.setDonacionId(1L);
        Donacion d2 = new Donacion();
        d2.setDonacionId(2L);

        Entrega entrega =
                new Entrega(
                        new EntidadBeneficiaria(1L, new Direccion(-34.0, -58.0, "Calle")),
                        List.of(d1, d2));
        entrega.setId(entregaId);
        entrega.setEstado(EstadoEntrega.PLANIFICADA);
        entrega.iniciarTraslado();

        when(entregaRepository.buscarPorId(entregaId)).thenReturn(Optional.of(entrega));

        // Act
        entregaService.reportarNoRecibida(entregaId, null);

        // Assert
        assertEquals(EstadoEntrega.NO_RECIBIDA, entrega.getEstado());
        verify(entregaRepository).guardar(entrega);
        verify(donacionesPort)
                .cambiarEstadoEnMasa(
                        eq(List.of(1L, 2L)), eq("FALLAR_ENTREGA"), anyString(), any(), eq(1L));
    }

    @Test
    void reportarNoRecibida_CuandoEstadoNoEsEnTraslado_EntoncesLanzaExcepcion() {
        Long entregaId = 1L;
        Donacion d1 = new Donacion();
        d1.setDonacionId(1L);
        Entrega entrega =
                new Entrega(
                        new EntidadBeneficiaria(1L, new Direccion(-34.0, -58.0, "Calle")),
                        List.of(d1));
        entrega.setId(entregaId);

        when(entregaRepository.buscarPorId(entregaId)).thenReturn(Optional.of(entrega));

        assertThrows(
                BusinessRuleException.class,
                () -> entregaService.reportarNoRecibida(entregaId, null));
    }

    @Test
    void confirmarRecepcion_SiDonacionesFalla_NoGuardaLaEntregaYPermiteReintentar() {
        Entrega entrega = entregaEnTraslado(1L);
        when(entregaRepository.buscarPorId(1L)).thenReturn(Optional.of(entrega));
        doThrow(new IllegalStateException("Donaciones no disponible"))
                .when(donacionesPort)
                .cambiarEstadoEnMasa(anyList(), eq("ENTREGAR"), anyString(), any(), any());

        assertThrows(IllegalStateException.class, () -> entregaService.confirmarRecepcion(1L));

        verify(entregaRepository, never()).guardar(any());
        verifyNoInteractions(notificacionService);
    }

    @Test
    void reportarNoRecibida_SiDonacionesFalla_NoGuardaLaEntrega() {
        Entrega entrega = entregaEnTraslado(1L);
        when(entregaRepository.buscarPorId(1L)).thenReturn(Optional.of(entrega));
        doThrow(new IllegalStateException("Donaciones no disponible"))
                .when(donacionesPort)
                .cambiarEstadoEnMasa(anyList(), eq("FALLAR_ENTREGA"), anyString(), any(), any());

        assertThrows(IllegalStateException.class, () -> entregaService.reportarNoRecibida(1L));

        verify(entregaRepository, never()).guardar(any());
    }

    @Test
    void confirmarRecepcion_GuardaDespuesDeDonacionesYNoFallaSiElAvisoFalla() {
        Entrega entrega = entregaEnTraslado(1L);
        when(entregaRepository.buscarPorId(1L)).thenReturn(Optional.of(entrega));
        doThrow(new IllegalStateException("Aviso no disponible"))
                .when(notificacionService)
                .notificarRealizadaConExito(entrega);

        entregaService.confirmarRecepcion(1L);

        assertEquals(EstadoEntrega.ENTREGADA, entrega.getEstado());
        var orden = inOrder(donacionesPort, entregaRepository);
        orden.verify(donacionesPort)
                .cambiarEstadoEnMasa(eq(List.of(1L)), eq("ENTREGAR"), anyString(), any(), eq(1L));
        orden.verify(entregaRepository).guardar(entrega);
    }

    private Entrega entregaEnTraslado(Long entregaId) {
        Donacion donacion = new Donacion();
        donacion.setDonacionId(1L);
        Entrega entrega =
                new Entrega(
                        new EntidadBeneficiaria(1L, new Direccion(-34.0, -58.0, "Calle")),
                        List.of(donacion));
        entrega.setId(entregaId);
        entrega.setEstado(EstadoEntrega.PLANIFICADA);
        entrega.iniciarTraslado();
        return entrega;
    }

    @Test
    void reintegrarADeposito_CuandoSeLlama_EntoncesVuelveAPendienteYNotificaDonaciones() {
        Long entregaId = 1L;
        Donacion d1 = new Donacion();
        d1.setDonacionId(10L);
        Entrega entrega =
                new Entrega(
                        new EntidadBeneficiaria(1L, new Direccion(-34.0, -58.0, "Calle")),
                        List.of(d1));
        entrega.setId(entregaId);
        entrega.setEstado(EstadoEntrega.PLANIFICADA);
        entrega.iniciarTraslado();
        entrega.marcarComoNoRecibida();

        when(entregaRepository.buscarPorId(entregaId)).thenReturn(Optional.of(entrega));

        entregaService.reintegrarADeposito(entregaId);

        assertEquals(EstadoEntrega.PENDIENTE, entrega.getEstado());
        verify(entregaRepository).guardar(entrega);
        verify(donacionesPort)
                .cambiarEstadoEnMasa(
                        eq(List.of(10L)), eq("REASIGNAR_POR_FALLO"), anyString(), any(), eq(1L));
    }

    @Test
    void iniciarTraslado_DesdePlanificada_PasaAEnTraslado() {
        Entrega entrega = crearEntrega(1L, 10L, EstadoEntrega.PLANIFICADA);

        entrega.iniciarTraslado();

        assertEquals(EstadoEntrega.EN_TRASLADO, entrega.getEstado());
    }

    @ParameterizedTest
    @EnumSource(value = EstadoEntrega.class, names = "PLANIFICADA", mode = EnumSource.Mode.EXCLUDE)
    @NullSource
    void iniciarTraslado_DesdeOtroEstado_RechazaSinCambiarEstado(EstadoEntrega estado) {
        Entrega entrega = crearEntrega(1L, 10L, estado);

        assertThrows(BusinessRuleException.class, entrega::iniciarTraslado);

        assertEquals(estado, entrega.getEstado());
    }

    @Test
    void iniciarTrasladoDeEntregas_Planificadas_SincronizaGuardaYNotifica() {
        Entrega primera = crearEntrega(1L, 10L, EstadoEntrega.PLANIFICADA);
        Entrega segunda = crearEntrega(2L, 20L, EstadoEntrega.PLANIFICADA);
        when(entregaRepository.buscarPorId(1L)).thenReturn(Optional.of(primera));
        when(entregaRepository.buscarPorId(2L)).thenReturn(Optional.of(segunda));

        entregaService.iniciarTrasladoDeEntregas(crearRuta(1L, 2L));

        assertEquals(EstadoEntrega.EN_TRASLADO, primera.getEstado());
        assertEquals(EstadoEntrega.EN_TRASLADO, segunda.getEstado());
        verify(donacionesPort)
                .cambiarEstado(
                        eq(10L), argThat(request -> "INICIAR_TRASLADO".equals(request.evento())));
        verify(donacionesPort)
                .cambiarEstado(
                        eq(20L), argThat(request -> "INICIAR_TRASLADO".equals(request.evento())));
        verify(entregaRepository).guardar(primera);
        verify(entregaRepository).guardar(segunda);
        verify(notificacionService).notificarInicioDeRuta(primera);
        verify(notificacionService).notificarInicioDeRuta(segunda);
    }

    @Test
    void iniciarTrasladoDeEntregas_UnaEntregaNoPlanificada_NoCambiaNingunaNiLlamaServicios() {
        Entrega primera = crearEntrega(1L, 10L, EstadoEntrega.PLANIFICADA);
        Entrega segunda = crearEntrega(2L, 20L, EstadoEntrega.PENDIENTE);
        when(entregaRepository.buscarPorId(1L)).thenReturn(Optional.of(primera));
        when(entregaRepository.buscarPorId(2L)).thenReturn(Optional.of(segunda));

        assertThrows(
                BusinessRuleException.class,
                () -> entregaService.iniciarTrasladoDeEntregas(crearRuta(1L, 2L)));

        assertEquals(EstadoEntrega.PLANIFICADA, primera.getEstado());
        assertEquals(EstadoEntrega.PENDIENTE, segunda.getEstado());
        verifyNoInteractions(donacionesPort, notificacionService);
        verify(entregaRepository, never()).guardar(any());
    }

    private Entrega crearEntrega(Long id, Long donacionId, EstadoEntrega estado) {
        Donacion donacion = new Donacion();
        donacion.setDonacionId(donacionId);
        Entrega entrega =
                new Entrega(
                        new EntidadBeneficiaria(1L, new Direccion(-34.0, -58.0, "Calle")),
                        List.of(donacion));
        entrega.setId(id);
        entrega.setEstado(estado);
        return entrega;
    }

    private Ruta crearRuta(Long... entregaIds) {
        Ruta ruta = new Ruta();
        ruta.setParadas(
                java.util.Arrays.stream(entregaIds)
                        .map(
                                id -> {
                                    Parada parada = new Parada();
                                    parada.setEntregaId(id);
                                    return parada;
                                })
                        .toList());
        return ruta;
    }

    // Helper
    private DonacionAsignadaDTO crearDonacionDTO(Long donacionId, Long entidadId) {
        EntidadBeneficiariaDTO entidad =
                new EntidadBeneficiariaDTO(
                        entidadId,
                        "Entidad " + entidadId,
                        "Calle " + entidadId + ", CABA",
                        -34.0,
                        -58.0);
        return new DonacionAsignadaDTO(donacionId, 5.0, 2.0, 0.5, entidad);
    }
}
