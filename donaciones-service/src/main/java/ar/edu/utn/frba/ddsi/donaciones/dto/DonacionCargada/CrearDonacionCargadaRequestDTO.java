package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.BienRequestDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record CrearDonacionCargadaRequestDTO(
        @NotNull(message = "Seleccioná un donante")
                @Positive(message = "Seleccioná un donante válido")
                Long donanteId,
        @NotBlank(message = "La descripción de la donación es obligatoria") String descripcion,
        @Valid @NotEmpty(message = "Cargá al menos un bien")
                List<@NotNull(message = "El bien es obligatorio") BienRequestDTO> bienes) {}
