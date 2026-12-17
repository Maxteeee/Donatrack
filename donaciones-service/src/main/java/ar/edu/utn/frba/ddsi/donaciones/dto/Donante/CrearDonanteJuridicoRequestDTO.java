package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoJuridico;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record CrearDonanteJuridicoRequestDTO(
        @NotNull TipoDocumento tipoDocumento,
        @NotBlank @NotNull String documento,
        @Valid @NotNull List<MedioDeContactoDTO> mediosDeContacto,
        @NotBlank @NotNull String razonSocial,
        String rubro,
        @NotNull TipoJuridico tipoJuridico,
        @Valid @NotNull List<RepresentanteRegistroDTO> representantes,
        @Valid DireccionDTO direccion) {}
