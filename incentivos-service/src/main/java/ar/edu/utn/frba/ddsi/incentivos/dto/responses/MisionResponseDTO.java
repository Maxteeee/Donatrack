package ar.edu.utn.frba.ddsi.incentivos.dto.responses;

public record MisionResponseDTO(
        Long id,
        String nombre,
        String descripcion,
        Integer cantidadObjetivo,
        InsigniaResponseDTO insignia,
        String tipoCriterio) {}
