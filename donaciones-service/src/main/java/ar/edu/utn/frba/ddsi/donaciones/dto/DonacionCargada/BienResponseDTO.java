package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import java.time.LocalDate;

public record BienResponseDTO(
        String nombre,
        Boolean usado,
        LocalDate fechaVencimiento,
        String descripcion,
        String foto,
        Double cantidad,
        SubCategoria subCategoria) {}
