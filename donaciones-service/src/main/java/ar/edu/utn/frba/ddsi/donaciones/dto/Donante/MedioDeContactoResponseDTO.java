package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoMedio;

public record MedioDeContactoResponseDTO(
        Long id, String valor, TipoMedio tipo, boolean esDefault) {}
