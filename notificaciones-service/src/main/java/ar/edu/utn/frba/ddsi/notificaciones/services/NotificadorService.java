package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.SincronizarContactoRequest;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.ContactoNotFoundException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.ValidationException;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.ContactoRepository;
import jakarta.validation.Validator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificadorService {
    private static final Logger log = LoggerFactory.getLogger(NotificadorService.class);

    private final ContactoRepository contactoRepository;
    private final RegistroNotificacionService registro;
    private final EnvioExternoService envioExterno;
    private final Validator validator;

    public NotificadorService(
            ContactoRepository contactoRepository,
            RegistroNotificacionService registro,
            EnvioExternoService envioExterno,
            Validator validator) {
        this.contactoRepository = contactoRepository;
        this.registro = registro;
        this.envioExterno = envioExterno;
        this.validator = validator;
    }

    public void procesarEnvio(NotificacionRequest request) {
        RegistroNotificacionService.Registro resultado;
        try {
            resultado = registro.registrar(request);
        } catch (DataIntegrityViolationException ex) {
            // El proxy de registro ya terminó el rollback. Consultar en una NUEVA transacción.
            resultado = registro.buscarExistente(request.eventId()).orElseThrow(() -> ex);
        }
        if (!resultado.creada()) {
            log.debug(
                    "Evento ya registrado: eventId={}, notificacionId={}",
                    request.eventId(),
                    resultado.id());
            return;
        }
        Long id = resultado.id(); // La transacción confirmó antes de intentar el envío.
        try {
            envioExterno.intentar(id);
        } catch (RuntimeException ex) {
            log.warn(
                    "No se pudo enviar externamente el aviso {}; permanece en la bandeja para {} {}",
                    id,
                    request.destinatarioTipo(),
                    request.destinatarioId(),
                    ex);
        }
    }

    @Transactional
    public void registrarContacto(SincronizarContactoRequest request) {
        validar(request);
        Contacto contacto =
                contactoRepository
                        .findByDestinatarioTipoAndDestinatarioId(
                                request.destinatarioTipo(), request.destinatarioId())
                        .orElseGet(
                                () ->
                                        new Contacto(
                                                request.destinatarioTipo(),
                                                request.destinatarioId(),
                                                request.nombre(),
                                                request.medio(),
                                                request.contacto()));
        contacto.actualizarDatos(request.nombre(), request.medio(), request.contacto());
        contactoRepository.save(contacto);
    }

    @Transactional(readOnly = true)
    public Contacto obtenerPorDestinatario(TipoDestinatario tipo, Long id) {
        return contactoRepository
                .findByDestinatarioTipoAndDestinatarioId(tipo, id)
                .orElseThrow(() -> new ContactoNotFoundException(tipo, id));
    }

    @Transactional(readOnly = true)
    public List<Contacto> listarContactos() {
        return contactoRepository.findAll();
    }

    private void validar(Object request) {
        if (request == null) throw new ValidationException("El request es obligatorio");
        var errores = validator.validate(request);
        if (!errores.isEmpty())
            throw new ValidationException(errores.iterator().next().getMessage());
    }
}
