package ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoPeriodo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import java.time.LocalDate;

public record NecesidadEntidadResponseDTO(
        Long id,
        String categoria,
        String subcategoria,
        UnidadMedida unidad,
        TipoNecesidad tipo,
        String descripcion,
        double cantidadSolicitada,
        double cantidadRecibida,
        LocalDate fechaCreacion,
        boolean satisfecha,
        TipoPeriodo periodoTipo,
        Integer periodoCantidad,
        double cantidadAsignada,
        double cantidadObjetivoEtapa,
        LocalDate fechaInicioEtapa,
        LocalDate fechaFinEtapa) {}
