package ar.edu.utn.frba.ddsi.incentivos.messaging;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.dto.BienDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.ConfirmarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.EventoDonacionIncentivosDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.EventoDonacionIncentivosDTO.Tipo;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.RegistrarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.services.PerfilService;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class DonacionesConsumerTest {

    private final LocalDate fecha = LocalDate.of(2026, 11, 23);
    private final PerfilService perfilService = mock(PerfilService.class);
    private final DonacionesConsumer consumer =
            new DonacionesConsumer(perfilService, mock(RabbitTemplate.class), "fallidos");

    @Test
    void donacionRegistradaSeSumaAlPerfilDelDonante() {
        var bienes = List.of(new BienDTO("Arroz", 2, "Alimentos", "Arroz"));

        consumer.procesar(evento(Tipo.REGISTRADA, bienes, null));

        verify(perfilService)
                .registrar(7L, new RegistrarDonacionRequestDTO(10L, fecha, bienes, 7L));
    }

    @Test
    void donacionEntregadaSeConfirmaCuandoYaEstabaRegistrada() {
        when(perfilService.tieneDonacionRegistrada(7L, 10L)).thenReturn(true);

        consumer.procesar(evento(Tipo.CONFIRMADA, List.of(), 3L));

        verify(perfilService).confirmar(7L, new ConfirmarDonacionRequestDTO(10L, fecha, 3L));
    }

    @Test
    void confirmacionDeUnaDonacionSinRegistrarNoSeDescarta() {
        when(perfilService.tieneDonacionRegistrada(7L, 10L)).thenReturn(false);

        assertThrows(
                IllegalStateException.class,
                () -> consumer.procesar(evento(Tipo.CONFIRMADA, List.of(), 3L)));
        verify(perfilService, never()).confirmar(any(), any());
    }

    private EventoDonacionIncentivosDTO evento(Tipo tipo, List<BienDTO> bienes, Long entidadId) {
        return new EventoDonacionIncentivosDTO(
                UUID.randomUUID(), tipo, 7L, 10L, fecha, bienes, entidadId);
    }
}
