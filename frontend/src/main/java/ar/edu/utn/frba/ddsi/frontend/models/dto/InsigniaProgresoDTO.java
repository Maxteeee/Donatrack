package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.time.LocalDate;

public record InsigniaProgresoDTO(
        Long insigniaId,
        String imagen,
        String textoDescriptivo,
        boolean ganada,
        LocalDate fechaGanada) {}
