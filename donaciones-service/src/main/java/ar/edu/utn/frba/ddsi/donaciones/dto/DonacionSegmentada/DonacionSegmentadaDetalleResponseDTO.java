package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada;

import java.time.LocalDate;
import java.util.List;

public record DonacionSegmentadaDetalleResponseDTO(
        Long id,
        String subCategoria,
        Integer cantidadBienesDiferentes,
        double cantidadBienesTotal,
        LocalDate fecha,
        String estadoActual,
        List<ActualizarEstadoDonacionResponseDTO> historial) {}
