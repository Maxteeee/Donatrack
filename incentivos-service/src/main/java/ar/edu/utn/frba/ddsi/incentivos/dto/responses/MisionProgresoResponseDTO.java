package ar.edu.utn.frba.ddsi.incentivos.dto.responses;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.EstadoMision;

public record MisionProgresoResponseDTO(
        Long misionId,
        String nombre,
        String descripcion,
        String insigniaRecompensa,
        int cantidadActual,
        int cantidadObjetivo,
        EstadoMision estado,
        boolean futura) {}
