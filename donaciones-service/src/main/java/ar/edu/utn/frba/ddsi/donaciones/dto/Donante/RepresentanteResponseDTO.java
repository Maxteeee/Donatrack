package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import java.util.List;

public record RepresentanteResponseDTO(
        Long id,
        MedioDeContactoResponseDTO medioPreferido,
        List<MedioDeContactoResponseDTO> mediosDeContacto) {}
