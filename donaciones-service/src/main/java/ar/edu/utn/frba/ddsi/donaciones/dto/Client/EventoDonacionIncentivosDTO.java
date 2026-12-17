package ar.edu.utn.frba.ddsi.donaciones.dto.Client;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Aviso a Incentivos de una donación registrada o entregada; viaja por el outbox y RabbitMQ. */
public record EventoDonacionIncentivosDTO(
        UUID eventId,
        Tipo tipo,
        Long donanteId,
        Long donacionId,
        LocalDate fecha,
        List<BienDTO> bienes,
        Long entidadId) {

    public enum Tipo {
        REGISTRADA,
        CONFIRMADA
    }

    public static EventoDonacionIncentivosDTO registrada(Long donanteId, DatosDonacionDTO datos) {
        return new EventoDonacionIncentivosDTO(
                UUID.randomUUID(),
                Tipo.REGISTRADA,
                donanteId,
                datos.donacionId(),
                datos.fecha(),
                datos.bienes(),
                null);
    }

    public static EventoDonacionIncentivosDTO confirmada(
            Long donanteId, ConfirmarDonacionDTO datos) {
        return new EventoDonacionIncentivosDTO(
                UUID.randomUUID(),
                Tipo.CONFIRMADA,
                donanteId,
                datos.donacionId(),
                datos.fecha(),
                List.of(),
                datos.entidadId());
    }
}
