package ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades;

import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada.DonacionSegmentadaResumenResponseDTO;
import java.time.LocalDate;
import java.util.List;

public record EtapaNecesidadResponseDTO(
        LocalDate fechaInicio,
        LocalDate fechaFin,
        Double cantidadObjetivo,
        List<DonacionSegmentadaResumenResponseDTO> donaciones) {}
