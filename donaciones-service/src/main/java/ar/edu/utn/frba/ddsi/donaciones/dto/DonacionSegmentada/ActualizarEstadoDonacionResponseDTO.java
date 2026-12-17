package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada;

import java.time.LocalDateTime;

public record ActualizarEstadoDonacionResponseDTO(
        String estadoAnterior, String estadoNuevo, LocalDateTime fecha, String motivo) {}
