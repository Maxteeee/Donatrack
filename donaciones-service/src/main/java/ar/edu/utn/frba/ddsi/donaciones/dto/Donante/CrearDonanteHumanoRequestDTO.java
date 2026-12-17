package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.Genero;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDocumento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;
import java.util.List;

public record CrearDonanteHumanoRequestDTO(
        @NotNull TipoDocumento tipoDocumento,
        @NotBlank @NotNull String documento,
        @Valid @NotNull List<MedioDeContactoDTO> mediosDeContacto,
        @NotBlank @NotNull String nombre,
        @NotBlank @NotNull String apellido,
        @NotNull @Past LocalDate fechaNacimiento,
        @NotNull Genero genero,
        @NotNull @Valid DireccionDTO direccion,
        Long usuarioAuthId) {}
