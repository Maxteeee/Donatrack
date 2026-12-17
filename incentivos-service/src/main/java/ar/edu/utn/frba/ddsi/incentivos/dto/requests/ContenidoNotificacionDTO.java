package ar.edu.utn.frba.ddsi.incentivos.dto.requests;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoNotificacion;
import java.time.Instant;

/** Contenido de un aviso; fechaEmision es el instante de emisión, no de entrega externa. */
public record ContenidoNotificacionDTO(
        TipoNotificacion tipo, String titulo, String mensaje, Instant fechaEmision) {}
