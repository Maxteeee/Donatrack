package ar.edu.utn.frba.ddsi.frontend.services;

import ar.edu.utn.frba.ddsi.frontend.integration.SeguimientoRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.*;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoEventoDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SeguimientoDonanteService {
    private static final DateTimeFormatter HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                    .withZone(ZoneId.of("America/Argentina/Buenos_Aires"));
    private final SeguimientoRestClient client;

    public SeguimientoDonanteService(SeguimientoRestClient client) {
        this.client = client;
    }

    public SeguimientoMapaDTO obtener(Long donanteId, boolean incluirEventos) {
        List<Segmento> segmentos;
        try {
            segmentos = client.obtenerTraslados(donanteId);
        } catch (RestClientException ex) {
            throw errorDonaciones(ex);
        }
        Map<Long, Segmento> propios =
                segmentos.stream().collect(Collectors.toMap(Segmento::id, s -> s));
        List<String> avisos = new ArrayList<>();
        PaginaHistorial historial = null;
        if (incluirEventos) {
            try {
                historial = obtenerEventos(donanteId, null);
            } catch (ResponseStatusException ex) {
                avisos.add("No se pudo actualizar el historial de entregas.");
            }
        }
        Logistica respuesta;
        try {
            respuesta =
                    segmentos.isEmpty()
                            ? new Logistica(List.of(), List.of())
                            : client.obtenerEntregas(segmentos.stream().map(Segmento::id).toList());
        } catch (RestClientException ex) {
            avisos.add("Logística no está disponible. No se pudieron actualizar los camiones.");
            return new SeguimientoMapaDTO(List.of(), List.of(), 0, false, avisos, historial);
        }
        avisos.addAll(respuesta.avisos());
        Map<String, List<Entrega>> porCamion = new TreeMap<>();
        Map<Long, Destino> destinos = new TreeMap<>();
        int activas = 0;
        for (Entrega entrega : respuesta.entregas()) {
            var ids = entrega.donacionIds().stream().filter(propios::containsKey).toList();
            if (ids.isEmpty()) continue;
            // No asociar un destino incompatible ni confiar en IDs que no pertenecen al usuario.
            if (ids.stream()
                    .anyMatch(
                            id ->
                                    !Objects.equals(
                                            propios.get(id).entidadId(), entrega.entidadId()))) {
                avisos.add(
                        "La entrega "
                                + entrega.id()
                                + " tiene un destino incompatible con Donaciones.");
                continue;
            }
            activas++;
            porCamion.computeIfAbsent(entrega.camionId(), id -> new ArrayList<>()).add(entrega);
            String nombre = propios.get(ids.getFirst()).entidadNombre();
            destinos.putIfAbsent(
                    entrega.entidadId(),
                    new Destino(
                            entrega.entidadId(),
                            nombre == null ? "Entidad #" + entrega.entidadId() : nombre,
                            entrega.direccion(),
                            entrega.latitudDestino(),
                            entrega.longitudDestino()));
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
                                            entregas.stream()
                                                    .map(Entrega::entidadId)
                                                    .distinct()
                                                    .sorted()
                                                    .toList(),
                                            posicion == null ? null : posicion.latitud(),
                                            posicion == null ? null : posicion.longitud(),
                                            posicion == null ? null : posicion.timestamp());
                                })
                        .toList();
        return new SeguimientoMapaDTO(
                camiones, List.copyOf(destinos.values()), activas, true, avisos, historial);
    }

    public PaginaHistorial obtenerEventos(Long donanteId, String cursor) {
        try {
            var pagina = client.obtenerEventos(donanteId, cursor);
            var eventos =
                    pagina.eventos().stream()
                            .map(
                                    e -> {
                                        String texto =
                                                switch (e.tipo()) {
                                                    case "INICIO" -> "Inicio del traslado";
                                                    case "ENTREGADA" -> "Entrega confirmada";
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
            return new ResponseStatusException(HttpStatus.NOT_FOUND, "Donante no encontrado", ex);
        if (ex instanceof RestClientResponseException response
                && response.getStatusCode().value() == 400)
            return new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Cursor de historial inválido", ex);
        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY, "No se pudo consultar el seguimiento de Donaciones", ex);
    }
}
