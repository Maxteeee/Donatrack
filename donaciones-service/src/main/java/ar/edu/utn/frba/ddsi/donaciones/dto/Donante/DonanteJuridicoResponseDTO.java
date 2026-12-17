package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoJuridico;
import java.util.List;

public record DonanteJuridicoResponseDTO(
        DonanteResponseDTO atributosBase,
        String razonSocial,
        Rubro rubro,
        TipoJuridico tipoJuridico,
        List<RepresentanteResponseDTO> representantes)
        implements DonanteDetalleDTO {}
