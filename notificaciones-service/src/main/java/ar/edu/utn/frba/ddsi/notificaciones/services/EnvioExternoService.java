package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.MedioContacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.ContactoRepository;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.MedioContactoRepository;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.notificacion.NotificacionRepository;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnvioExternoService {
    private final ContactoRepository contactos;
    private final MedioContactoRepository medios;
    private final NotificacionRepository notificaciones;
    private final Notificador notificador;

    public EnvioExternoService(
            ContactoRepository contactos,
            MedioContactoRepository medios,
            NotificacionRepository notificaciones,
            Notificador notificador) {
        this.contactos = contactos;
        this.medios = medios;
        this.notificaciones = notificaciones;
        this.notificador = notificador;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void intentar(Long id) {
        var aviso = notificaciones.findById(id).orElseThrow();
        var contacto =
                contactos.findByDestinatarioTipoAndDestinatarioId(
                        aviso.getDestinatarioTipo(), aviso.getDestinatarioId());
        if (contacto.isEmpty()) {
            LoggerFactory.getLogger(getClass())
                    .debug(
                            "Aviso {} guardado en bandeja sin contacto externo para {} {}",
                            id,
                            aviso.getDestinatarioTipo(),
                            aviso.getDestinatarioId());
            return;
        }
        var destinatario = contacto.get();
        var medio =
                medios.save(new MedioContacto(destinatario.getMedio(), destinatario.getContacto()));
        aviso.setContacto(destinatario);
        aviso.setMedio(medio);
        notificaciones.saveAndFlush(aviso);
        try {
            notificador.notificar(aviso);
        } catch (RuntimeException ex) {
            LoggerFactory.getLogger(getClass())
                    .warn("Falló el envío externo del aviso {}; se conserva en bandeja", id, ex);
        }
        notificaciones.save(aviso);
        if (Boolean.TRUE.equals(aviso.getEnviada())) {
            LogNegocio.info(
                    LoggerFactory.getLogger(getClass()),
                    "Notificación aceptada por proveedor: notificacionId={}, medio={}",
                    id,
                    destinatario.getMedio());
        }
    }
}
