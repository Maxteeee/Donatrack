package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import java.util.List;

public record SeguimientoPaginaDTO(
        List<SeguimientoEventoResponseDTO> eventos, String siguienteCursor, boolean hayMas) {}
