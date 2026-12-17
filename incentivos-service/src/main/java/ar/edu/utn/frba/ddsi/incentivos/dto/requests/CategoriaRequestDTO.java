package ar.edu.utn.frba.ddsi.incentivos.dto.requests;

import java.util.List;

public record CategoriaRequestDTO(
        String nombre, Long siguienteCategoriaId, List<Long> misionesIds) {}
