package ar.edu.utn.frba.ddsi.frontend.services;

import ar.edu.utn.frba.ddsi.frontend.integration.EntidadRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.SeguimientoRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.Entrega;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.Logistica;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.Segmento;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoEventoDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO.Camion;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO.Destino;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO.PaginaHistorial;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Arma el mapa de seguimiento de una entidad beneficiaria: los camiones que traen donaciones hacia
 * ella.
 */
@Service
public class SeguimientoEntidadService {
    private static final DateTimeFormatter HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                    .withZone(ZoneId.of("America/Argentina/Buenos_Aires"));

    private final EntidadRestClient donaciones;
    private final SeguimientoRestClient logistica;

    public SeguimientoEntidadService(
            EntidadRestClient donaciones, SeguimientoRestClient logistica) {
        this.donaciones = donaciones;
        this.logistica = logistica;
    }

    public SeguimientoMapaDTO obtener(Long entidadId, boolean incluirEventos) {
        List<Segmento> segmentos;
        try {
            segmentos = donaciones.obtenerTraslados(entidadId);
        } catch (RestClientException ex) {
            throw errorDonaciones(ex);
        }
        Map<Long, Segmento> propios =
                segmentos.stream().collect(Collectors.toMap(Segmento::id, s -> s));
        List<String> avisos = new ArrayList<>();
        PaginaHistorial historial = null;
        if (incluirEventos) {
            try {
                historial = obtenerEventos(entidadId, null);
            } catch (ResponseStatusException ex) {
                avisos.add("No se pudo actualizar el historial de entregas.");
            }
        }
        Logistica respuesta;
        try {
            respuesta =
                    segmentos.isEmpty()
                            ? new Logistica(List.of(), List.of())
                            : logistica.obtenerEntregas(
                                    segmentos.stream().map(Segmento::id).toList());
        } catch (RestClientException ex) {
            avisos.add("Logística no está disponible. No se pudieron actualizar los camiones.");
            return new SeguimientoMapaDTO(List.of(), List.of(), 0, false, avisos, historial);
        }
        avisos.addAll(respuesta.avisos());

        Map<String, List<Entrega>> porCamion = new TreeMap<>();
        Destino destino = null;
        int activas = 0;
        for (Entrega entrega : respuesta.entregas()) {
            var ids = entrega.donacionIds().stream().filter(propios::containsKey).toList();
            if (ids.isEmpty()) continue;
            // Solo se muestran entregas que Logística también dirige a esta entidad.
            if (!Objects.equals(entrega.entidadId(), entidadId)) {
                avisos.add(
                        "La entrega "
                                + entrega.id()
                                + " tiene un destino incompatible con Donaciones.");
                continue;
            }
            activas++;
            porCamion.computeIfAbsent(entrega.camionId(), id -> new ArrayList<>()).add(entrega);
            if (destino == null) {
                String nombre = propios.get(ids.getFirst()).entidadNombre();
                destino =
                        new Destino(
                                entidadId,
                                nombre == null ? "Tu organización" : nombre,
                                entrega.direccion(),
                                entrega.latitudDestino(),
                                entrega.longitudDestino());
            }
        }
        List<Camion> camiones =
                porCamion.entrySet().stream()
                        .map(
                                entry -> {
                                    var entregas = entry.getValue();
                                    var primera = entregas.getFirst();
                                    var posicion = primera.ubicacion();
                                    return new Camion(
                                            entry.getKey(),
                                            primera.patente(),
                                            entregas.stream()
                                                    .flatMap(e -> e.donacionIds().stream())
                                                    .filter(propios::containsKey)
                                                    .distinct()
                                                    .sorted()
                                                    .map(
                                                            id ->
                                                                    "Donación #"
                                                                            + id
                                                                            + ": "
                                                                            + propios.get(id)
                                                                                    .descripcion())
                                                    .toList(),
                                            List.of(entidadId),
                                            posicion == null ? null : posicion.latitud(),
                                            posicion == null ? null : posicion.longitud(),
                                            posicion == null ? null : posicion.timestamp());
                                })
                        .toList();
        return new SeguimientoMapaDTO(
                camiones,
                destino == null ? List.of() : List.of(destino),
                activas,
                true,
                avisos,
                historial);
    }

    public PaginaHistorial obtenerEventos(Long entidadId, String cursor) {
        try {
            var pagina = donaciones.obtenerEventos(entidadId, cursor);
            var eventos =
                    pagina.eventos().stream()
                            .map(
                                    e -> {
                                        String texto =
                                                switch (e.tipo()) {
                                                    case "INICIO" -> "Salió hacia tu organización";
                                                    case "ENTREGADA" -> "Recepción confirmada";
                                                    case "NO_ENTREGADA" -> "Entrega no recibida";
                                                    default ->
                                                            throw new ResponseStatusException(
                                                                    HttpStatus.BAD_GATEWAY,
                                                                    "Evento de seguimiento desconocido");
                                                };
                                        return new SeguimientoEventoDTO(
                                                e.id(),
                                                e.donacionSegmentadaId(),
                                                HORA.format(e.fecha().toInstant()),
                                                "Donación #"
                                                        + e.donacionSegmentadaId()
                                                        + " — "
                                                        + texto
                                                        + (e.motivo() == null
                                                                        || e.motivo().isBlank()
                                                                ? ""
                                                                : ". " + e.motivo()));
                                    })
                            .toList();
            return new PaginaHistorial(eventos, pagina.siguienteCursor(), pagina.hayMas());
        } catch (RestClientException ex) {
            throw errorDonaciones(ex);
        }
    }

    private ResponseStatusException errorDonaciones(RestClientException ex) {
        if (ex instanceof RestClientResponseException response
                && response.getStatusCode().value() == 404)
            return new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Entidad beneficiaria no encontrada", ex);
        if (ex instanceof RestClientResponseException response
                && response.getStatusCode().value() == 400)
            return new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Cursor de historial inválido", ex);
        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY, "No se pudo consultar el seguimiento de Donaciones", ex);
    }
}
