package ar.edu.utn.frba.ddsi.notificaciones.dto;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoMedio;
import jakarta.validation.constraints.*;

public record SincronizarContactoRequest(
        @NotNull TipoDestinatario destinatarioTipo,
        @NotNull @Positive Long destinatarioId,
        @NotBlank @Size(max = 255) String nombre,
        @NotNull TipoMedio medio,
        @NotBlank @Size(max = 255) String contacto) {}
