package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.Genero;

public record DonanteHumanoResponseDTO(
        DonanteResponseDTO atributosBase,
        String nombre,
        String apellido,
        Integer edad,
        Genero genero,
        DireccionDTO direccion)
        implements DonanteDetalleDTO {}
