package ar.edu.utn.frba.ddsi.incentivos.dto.requests;

public record MisionRequestDTO(
        String nombre,
        String descripcion,
        Integer cantidadObjetivo,
        Long insigniaId,
        String tipoCriterio) {}
