package ar.edu.utn.frba.ddsi.donaciones.clients;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.common.outbox.OutboxWriter;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.BienDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ConfirmarDonacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.DatosDonacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.EventoDonacionIncentivosDTO;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class IncentivosOutboxAdapterTest {

    private final LocalDate fecha = LocalDate.of(2026, 11, 23);
    private final OutboxWriter outbox = mock(OutboxWriter.class);
    private final IncentivosRestAdapter rest = mock(IncentivosRestAdapter.class);
    private final IncentivosOutboxAdapter adapter = new IncentivosOutboxAdapter(outbox, rest);

    IncentivosOutboxAdapterTest() {
        ReflectionTestUtils.setField(adapter, "exchange", "incentivos.exchange");
    }

    @Test
    void donacionRegistradaQuedaEnElOutboxSinLlamarAIncentivos() {
        var bienes = List.of(new BienDTO("Arroz", 2, "Alimentos", "Arroz"));

        adapter.enviarNuevaDonacion(7L, new DatosDonacionDTO(10L, fecha, bienes, 7L));

        var evento = ArgumentCaptor.forClass(EventoDonacionIncentivosDTO.class);
        var eventId = ArgumentCaptor.forClass(UUID.class);
        verify(outbox)
                .append(
                        eventId.capture(),
                        evento.capture(),
                        eq("incentivos.exchange"),
                        eq("donacion.registrada"));
        assertEquals(EventoDonacionIncentivosDTO.Tipo.REGISTRADA, evento.getValue().tipo());
        assertEquals(7L, evento.getValue().donanteId());
        assertEquals(10L, evento.getValue().donacionId());
        assertEquals(bienes, evento.getValue().bienes());
        assertEquals(eventId.getValue(), evento.getValue().eventId());
        verifyNoInteractions(rest);
    }

    @Test
    void donacionEntregadaQuedaEnElOutboxConLaEntidad() {
        adapter.enviarDonacionExitosa(7L, new ConfirmarDonacionDTO(10L, fecha, 3L));

        var evento = ArgumentCaptor.forClass(EventoDonacionIncentivosDTO.class);
        verify(outbox)
                .append(
                        any(),
                        evento.capture(),
                        eq("incentivos.exchange"),
                        eq("donacion.confirmada"));
        assertEquals(EventoDonacionIncentivosDTO.Tipo.CONFIRMADA, evento.getValue().tipo());
        assertEquals(3L, evento.getValue().entidadId());
        verifyNoInteractions(rest);
    }

    @Test
    void elAltaDelPerfilSigueSiendoDirecta() {
        adapter.notificarNuevoDonante(7L, "Ana");

        verify(rest).notificarNuevoDonante(7L, "Ana");
        verifyNoInteractions(outbox);
    }
}
