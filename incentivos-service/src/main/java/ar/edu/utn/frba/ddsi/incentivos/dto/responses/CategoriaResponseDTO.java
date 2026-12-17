package ar.edu.utn.frba.ddsi.incentivos.dto.responses;

import java.util.List;

public record CategoriaResponseDTO(
        Long id, String nombre, Long siguienteCategoriaId, List<MisionResponseDTO> misiones) {}
