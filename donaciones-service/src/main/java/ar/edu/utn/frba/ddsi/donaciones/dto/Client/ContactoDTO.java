package ar.edu.utn.frba.ddsi.donaciones.dto.Client;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDestinatario;

public record ContactoDTO(
        TipoDestinatario destinatarioTipo,
        Long destinatarioId,
        String nombre,
        String medio,
        String contacto) {}
