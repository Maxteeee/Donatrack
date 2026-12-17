package ar.edu.utn.frba.ddsi.logisticaservice.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.NotificacionEntregaRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.*;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.TipoNotificacion;
import ar.edu.utn.frba.ddsi.logisticaservice.services.ports.DonacionesPort;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;

class NotificacionServiceTest {
    @ParameterizedTest
    @EnumSource(TipoNotificacion.class)
    void emiteUnLoteConTodosLosSegmentosYMetadatos(TipoNotificacion tipo) {
        var port = mock(DonacionesPort.class);
        var service = new NotificacionService(port);
        var entidad = mock(EntidadBeneficiaria.class);
        when(entidad.getIdExterno()).thenReturn(50L);
        var entrega =
                new Entrega(
                        entidad,
                        List.of(donacion(10L), donacion(11L), donacion(12L), donacion(10L)));
        entrega.setId(20L);
        entrega.setCamionId("truck-a");
        Instant antes = Instant.now();
        switch (tipo) {
            case EN_CAMINO -> service.notificarInicioDeRuta(entrega);
            case RECEPCION_CONFIRMADA -> service.notificarRealizadaConExito(entrega);
            case ENTREGA_FALLIDA -> service.notificarNoSatisfactoria(entrega, "No recibida");
        }
        var captor = ArgumentCaptor.forClass(NotificacionEntregaRequestDTO.class);
        verify(port).enviarNotificacionDeEntrega(captor.capture());
        verifyNoMoreInteractions(port);
        var request = captor.getValue();
        assertEquals(List.of(10L, 11L, 12L), request.donacionIds());
        assertEquals(50L, request.entidadId());
        assertEquals(tipo, request.tipo());
        assertFalse(request.titulo().isBlank());
        assertFalse(request.mensaje().isBlank());
        if (tipo == TipoNotificacion.EN_CAMINO) {
            assertTrue(request.mensaje().contains("/donante/mapa-seguimiento"));
            assertTrue(request.mensaje().contains("/entidad-beneficiaria/mapa-seguimiento"));
        }
        assertFalse(request.fechaEmision().isBefore(antes));
        assertFalse(request.fechaEmision().isAfter(Instant.now()));
    }

    private Donacion donacion(Long id) {
        var donacion = new Donacion();
        donacion.setDonacionId(id);
        return donacion;
    }
}
