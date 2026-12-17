package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.ValidationException;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.notificacion.NotificacionRepository;
import jakarta.validation.Validator;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class RegistroNotificacionService {
    private final NotificacionRepository notificaciones;
    private final Validator validator;

    public RegistroNotificacionService(NotificacionRepository notificaciones, Validator validator) {
        this.notificaciones = notificaciones;
        this.validator = validator;
    }

    public record Registro(Long id, boolean creada) {}

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public Optional<Registro> buscarExistente(UUID eventId) {
        return eventId == null
                ? Optional.empty()
                : notificaciones
                        .findByEventId(eventId.toString())
                        .map(n -> new Registro(n.getId(), false));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Registro registrar(NotificacionRequest request) {
        if (request == null) throw new ValidationException("El request es obligatorio");
        var errores = validator.validate(request);
        if (!errores.isEmpty())
            throw new ValidationException(errores.iterator().next().getMessage());
        if (request.eventId() != null) {
            var existente = notificaciones.findByEventId(request.eventId().toString());
            if (existente.isPresent()) return new Registro(existente.get().getId(), false);
        }
        var notificacion =
                new Notificacion(
                        request.destinatarioTipo(),
                        request.destinatarioId(),
                        request.tipo(),
                        request.titulo(),
                        request.mensaje(),
                        request.fechaEmision());
        notificacion.setEventId(request.eventId() == null ? null : request.eventId().toString());
        Long id = notificaciones.saveAndFlush(notificacion).getId();
        LogNegocio.info(
                log,
                "Notificación guardada en bandeja: notificacionId={}, destinatarioTipo={}, destinatarioId={}, eventId={}",
                id,
                request.destinatarioTipo(),
                request.destinatarioId(),
                request.eventId());
        return new Registro(id, true);
    }
}
