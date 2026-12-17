package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.donaciones.controllers.NotificacionLogisticaController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.advice.GlobalExceptionHandler;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Notificaciones.NotificacionEntregaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNotificacion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.*;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class NotificacionLogisticaServiceTest {
    private final DonacionSegmentadaRepository donaciones =
            mock(DonacionSegmentadaRepository.class);
    private final EntidadBeneficiariaRepository entidades =
            mock(EntidadBeneficiariaRepository.class);
    private final NotificacionesPort notificaciones = mock(NotificacionesPort.class);
    private final NotificacionLogisticaService service =
            new NotificacionLogisticaService(donaciones, entidades, notificaciones);

    @ParameterizedTest
    @EnumSource(
            value = TipoNotificacion.class,
            names = {"EN_CAMINO", "RECEPCION_CONFIRMADA", "ENTREGA_FALLIDA"})
    void notificaTodosLosDonantesUnaVezYLaEntidadConservandoContenido(TipoNotificacion tipo) {
        Donante a = mock(Donante.class);
        when(a.getId()).thenReturn(1L);
        Donante b = mock(Donante.class);
        when(b.getId()).thenReturn(2L);
        EntidadBeneficiaria entidad = mock(EntidadBeneficiaria.class);
        when(entidades.buscarPorId(1L)).thenReturn(Optional.of(entidad));
        var segmentos = List.of(segmento(a), segmento(a), segmento(b));
        when(donaciones.buscarConDonantePorIds(Set.of(10L, 11L, 12L))).thenReturn(segmentos);
        var request = request(tipo, List.of(10L, 11L, 12L, 10L));

        service.notificarEntrega(request);

        ContenidoNotificacionDTO contenido =
                new ContenidoNotificacionDTO(
                        request.tipo(),
                        request.titulo(),
                        request.mensaje(),
                        request.fechaEmision());
        verify(notificaciones).enviarNotificacion(a, contenido);
        verify(notificaciones).enviarNotificacion(b, contenido);
        verify(notificaciones).enviarNotificacion(entidad, contenido);
        verifyNoMoreInteractions(notificaciones);
        verify(donaciones).buscarConDonantePorIds(Set.of(10L, 11L, 12L));
    }

    @Test
    void referenciasAusentesSeRechazanAntesDePublicarAvisosParciales() {
        var request = request(TipoNotificacion.EN_CAMINO, List.of(10L, 11L));
        when(donaciones.buscarConDonantePorIds(Set.of(10L, 11L))).thenReturn(List.of());
        assertThrows(NotFoundException.class, () -> service.notificarEntrega(request));
        verifyNoInteractions(notificaciones, entidades);
        when(donaciones.buscarConDonantePorIds(Set.of(10L, 11L)))
                .thenReturn(
                        List.of(mock(DonacionSegmentada.class), mock(DonacionSegmentada.class)));
        when(entidades.buscarPorId(1L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.notificarEntrega(request));
        verifyNoInteractions(notificaciones);
    }

    @Test
    void contratoHttpRecibeTodosLosSegmentosYRechazaListaVacia() throws Exception {
        var mockService = mock(NotificacionLogisticaService.class);
        var mvc =
                MockMvcBuilders.standaloneSetup(new NotificacionLogisticaController(mockService))
                        .setControllerAdvice(new GlobalExceptionHandler())
                        .build();
        mvc.perform(
                        post("/notificaciones-logistica")
                                .contentType("application/json")
                                .content(
                                        """
                {"donacionIds":[10,11,12],"entidadId":1,"tipo":"EN_CAMINO",
                 "titulo":"Título","mensaje":"Mensaje","fechaEmision":"2026-10-10T01:30:00Z"}
                """))
                .andExpect(status().isOk());
        verify(mockService)
                .notificarEntrega(request(TipoNotificacion.EN_CAMINO, List.of(10L, 11L, 12L)));
        mvc.perform(
                        post("/notificaciones-logistica")
                                .contentType("application/json")
                                .content(
                                        """
                {"donacionIds":[],"entidadId":1,"tipo":"EN_CAMINO",
                 "titulo":"Título","mensaje":"Mensaje","fechaEmision":"2026-10-10T01:30:00Z"}
                """))
                .andExpect(status().isBadRequest());
        verifyNoMoreInteractions(mockService);
    }

    private DonacionSegmentada segmento(Donante donante) {
        var segmento = mock(DonacionSegmentada.class);
        when(segmento.getDonante()).thenReturn(donante);
        return segmento;
    }

    private NotificacionEntregaRequestDTO request(TipoNotificacion tipo, List<Long> ids) {
        return new NotificacionEntregaRequestDTO(
                ids, 1L, tipo, "Título", "Mensaje", Instant.parse("2026-10-10T01:30:00Z"));
    }
}
