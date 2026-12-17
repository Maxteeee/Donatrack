package ar.edu.utn.frba.ddsi.frontend.services;

import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonacionFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

@Service
public class RegistroDonacionService {
    private static final Logger log = LoggerFactory.getLogger(RegistroDonacionService.class);
    private final AlmacenImagenes imagenes;
    private final DonacionesRestClient donaciones;
    private final ObjectMapper objectMapper;

    public RegistroDonacionService(
            AlmacenImagenes imagenes, DonacionesRestClient donaciones, ObjectMapper objectMapper) {
        this.imagenes = imagenes;
        this.donaciones = donaciones;
        this.objectMapper = objectMapper;
    }

    public void registrar(RegistroDonacionFormDTO form, List<SubcategoriaDTO> subcategorias) {
        var archivos = form.getBienes().stream().map(b -> b.getArchivoFoto()).toList();
        var referencias = imagenes.guardar("bienes", archivos, Integer.MAX_VALUE);
        var pendientes = referencias.iterator();
        for (var bien : form.getBienes()) {
            var archivo = bien.getArchivoFoto();
            bien.setFoto(archivo == null || archivo.isEmpty() ? null : pendientes.next());
        }
        try {
            donaciones.crearDonacion(form, subcategorias);
        } catch (RestClientException ex) {
            if (ex instanceof RestClientResponseException respuesta
                    && respuesta.getStatusCode().is4xxClientError()) {
                imagenes.descartar(referencias);
                throw rechazo(respuesta);
            }
            log.debug(
                    "Alta de donación con resultado incierto; se conservan archivos: cantidad={}",
                    referencias.size());
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No pudimos verificar el registro. Consultá el depósito antes de volver a enviarlo.",
                    ex);
        } finally {
            // La referencia se genera en el servidor; nunca se reutiliza desde el formulario.
            form.getBienes().forEach(b -> b.setFoto(null));
        }
    }

    private RegistroDonacionRechazadaException rechazo(RestClientResponseException respuesta) {
        String mensaje = "No se pudo registrar la donación. Revisá los datos e intentá nuevamente.";
        Map<String, String> campos = new LinkedHashMap<>();
        try {
            ErrorBackend error =
                    objectMapper.readValue(respuesta.getResponseBodyAsString(), ErrorBackend.class);
            if (error != null) {
                if (error.message() != null && !error.message().isBlank())
                    mensaje = error.message();
                if (error.fieldErrors() != null)
                    error.fieldErrors()
                            .forEach(
                                    (campo, detalle) -> {
                                        if (campo != null && detalle != null && !detalle.isBlank())
                                            campos.put(campo, detalle);
                                    });
            }
        } catch (RuntimeException ignored) {
            // Un cuerpo de error ajeno al contrato conserva el aviso general.
        }
        return new RegistroDonacionRechazadaException(
                respuesta.getStatusCode(), mensaje, campos, respuesta);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ErrorBackend(String message, Map<String, String> fieldErrors) {}
}
