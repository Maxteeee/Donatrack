package ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNecesidad;
import java.time.LocalDate;
import java.util.List;

public record NecesidadesResponseDTO(
        Long id,
        String subcategoria,
        TipoNecesidad tipo,
        String descripcion,
        Double cantidadSolicitada,
        LocalDate fechaCreacion,
        List<EtapaNecesidadResponseDTO> etapas) {}
