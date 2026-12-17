package ar.edu.utn.frba.ddsi.donaciones.clients;

import ar.edu.utn.frba.ddsi.common.observabilidad.ObservabilidadAlta;
import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.NotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.MedioDeContacto;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDestinatario;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class NotificacionesRestAdapter implements NotificacionesPort {

    private static final Logger log = LoggerFactory.getLogger(NotificacionesRestAdapter.class);

    private final RestTemplate restTemplate;

    public NotificacionesRestAdapter(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Value("${notificaciones.base-url}")
    private String baseUrl;

    @Value("${app.auth.internal-token}")
    private String internalToken;

    @Override
    public void enviarNotificacion(Donante donante, ContenidoNotificacionDTO contenido) {
        NotificacionDTO notificacion =
                new NotificacionDTO(
                        TipoDestinatario.DONANTE,
                        donante.getId(),
                        contenido.tipo(),
                        contenido.titulo(),
                        contenido.mensaje(),
                        contenido.fechaEmision());
        enviar(notificacion);
    }

    @Override
    public void enviarNotificacion(
            EntidadBeneficiaria entidadBeneficiaria, ContenidoNotificacionDTO contenido) {
        NotificacionDTO notificacion =
                new NotificacionDTO(
                        TipoDestinatario.ENTIDAD_BENEFICIARIA,
                        entidadBeneficiaria.getId(),
                        contenido.tipo(),
                        contenido.titulo(),
                        contenido.mensaje(),
                        contenido.fechaEmision());
        enviar(notificacion);
    }

    @Override
    public void sincronizarContactoDonante(Donante donante) {
        MedioDeContacto medioDefault = donante.getMedioDefault();
        sincronizarContacto(
                TipoDestinatario.DONANTE,
                donante.getId(),
                donante.nombre(),
                medioDefault.getTipo().toString(),
                medioDefault.getValor());
    }

    @Override
    public void sincronizarContactoEntidadBeneficiaria(EntidadBeneficiaria entidadBeneficiaria) {
        sincronizarContacto(
                TipoDestinatario.ENTIDAD_BENEFICIARIA,
                entidadBeneficiaria.getId(),
                entidadBeneficiaria.getRazonSocial(),
                entidadBeneficiaria.getTelefono().getTipo().toString(),
                entidadBeneficiaria.getTelefono().getValor());
    }

    private void enviar(NotificacionDTO notificacion) {
        restTemplate.exchange(
                baseUrl + "/notificaciones",
                HttpMethod.POST,
                new HttpEntity<>(notificacion, headers()),
                String.class);
        log.debug("Notificacion enviada al destinatario ID: {}", notificacion.destinatarioId());
    }

    private HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(InternalTokenOrAdminAuthorizationManager.HEADER, internalToken);
        return headers;
    }

    private void sincronizarContacto(
            TipoDestinatario destinatarioTipo,
            Long destinatarioId,
            String nombre,
            String medio,
            String contactoVal) {
        try (var etapa =
                ObservabilidadAlta.actual()
                        .iniciarEtapa(
                                "sincronizar_contacto",
                                destinatarioTipo.name().toLowerCase(java.util.Locale.ROOT))) {
            try {
                ContactoDTO contacto =
                        new ContactoDTO(
                                destinatarioTipo, destinatarioId, nombre, medio, contactoVal);
                restTemplate.exchange(
                        baseUrl + "/contactos",
                        HttpMethod.POST,
                        new HttpEntity<>(contacto, headers()),
                        String.class);
                log.debug("Contacto sincronizado para {}: {}", destinatarioTipo, destinatarioId);
            } catch (Exception e) {
                etapa.fallar(e);
                log.warn(
                        "Contacto sin sincronizar: destinatarioTipo={}, destinatarioId={}",
                        destinatarioTipo,
                        destinatarioId,
                        e);
            }
        }
    }
}
