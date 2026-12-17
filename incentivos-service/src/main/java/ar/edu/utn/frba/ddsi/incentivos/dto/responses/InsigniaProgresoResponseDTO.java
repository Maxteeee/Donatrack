package ar.edu.utn.frba.ddsi.incentivos.dto.responses;

import java.time.LocalDate;

public record InsigniaProgresoResponseDTO(
        Long insigniaId,
        String imagen,
        String textoDescriptivo,
        boolean ganada,
        LocalDate fechaGanada) {}
