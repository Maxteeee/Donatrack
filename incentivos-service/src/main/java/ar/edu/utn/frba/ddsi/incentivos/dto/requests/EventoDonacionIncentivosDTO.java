package ar.edu.utn.frba.ddsi.incentivos.dto.requests;

import ar.edu.utn.frba.ddsi.incentivos.dto.BienDTO;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Aviso que Donaciones publica (vía outbox) cuando se registra o se entrega una donación. */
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
}
