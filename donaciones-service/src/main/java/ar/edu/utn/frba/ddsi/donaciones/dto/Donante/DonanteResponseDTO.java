package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDocumento;
import java.util.List;

public record DonanteResponseDTO(
        Long id,
        TipoDocumento tipoDocumento,
        String documento,
        List<MedioDeContactoResponseDTO> mediosDeContacto) {}
