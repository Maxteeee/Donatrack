package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada;

import java.time.LocalDate;
import java.util.List;

public record DonacionCargadaDetalleResponseDTO(
        Long id,
        String descripcion,
        LocalDate fecha,

        // Campo opcional si quiero devolver en que segmentos se dividio
        List<DonacionSegmentadaResumenResponseDTO> segmentos) {}
