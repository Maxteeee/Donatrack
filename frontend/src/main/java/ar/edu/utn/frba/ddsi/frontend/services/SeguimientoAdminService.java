package ar.edu.utn.frba.ddsi.frontend.services;

import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient.EntregaCamion;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CamionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.Ubicacion;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO.Camion;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO.Destino;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

/** Seguimiento de la flota con ruta asignada; las entregas solo aportan detalles. */
@Service
public class SeguimientoAdminService {
    private final LogisticaRestClient logistica;

    public SeguimientoAdminService(LogisticaRestClient logistica) {
        this.logistica = logistica;
    }

    public SeguimientoMapaDTO obtener() {
        try {
            return obtener(logistica.obtenerCamiones());
        } catch (RestClientException ex) {
            return SeguimientoMapaDTO.error(
                    "Logística no está disponible. No se pudo consultar la flota.");
        }
    }

    /** La página inicial comparte la misma flota con la tabla y el contador. */
    public SeguimientoMapaDTO obtener(List<CamionDTO> flota) {
        Map<String, CamionDTO> enRuta = new TreeMap<>();
        flota.stream().filter(CamionDTO::enRuta).forEach(c -> enRuta.put(c.id(), c));
        List<String> avisos = new ArrayList<>();
        Map<String, List<EntregaCamion>> porCamion = new TreeMap<>();
        try {
            logistica
                    .obtenerEntregasPorCamion()
                    .forEach(
                            (id, entregas) -> {
                                if (enRuta.containsKey(id))
                                    porCamion.put(
                                            id,
                                            entregas.stream()
                                                    .filter(e -> "EN_TRASLADO".equals(e.estado()))
                                                    .toList());
                            });
        } catch (RestClientException ex) {
            avisos.add("No se pudo consultar el detalle de las entregas en traslado.");
        }
        Map<String, Ubicacion> posiciones = new TreeMap<>();
        try {
            logistica
                    .obtenerUbicaciones()
                    .forEach(
                            u ->
                                    posiciones.merge(
                                            u.camionId(), u, SeguimientoAdminService::masReciente));
        } catch (RestClientException ex) {
            avisos.add("No se pudieron consultar las ubicaciones de los camiones.");
        }
        Map<Long, Destino> destinos = new TreeMap<>();
        porCamion.values().stream()
                .flatMap(List::stream)
                .forEach(
                        entrega -> {
                            if (entrega.entidad() == null
                                    || entrega.entidad().idExterno() == null) {
                                avisos.add(
                                        "La entrega "
                                                + entrega.id()
                                                + " no tiene una entidad de destino identificable.");
                                return;
                            }
                            var entidad = entrega.entidad();
                            var direccion = entidad.direccion();
                            destinos.putIfAbsent(
                                    entidad.idExterno(),
                                    new Destino(
                                            entidad.idExterno(),
                                            "Entidad #" + entidad.idExterno(),
                                            direccion == null ? null : direccion.direccionTexto(),
                                            direccion == null ? null : direccion.latitud(),
                                            direccion == null ? null : direccion.longitud()));
                        });
        var camiones =
                enRuta.values().stream()
                        .map(
                                camion -> {
                                    var entregas = porCamion.getOrDefault(camion.id(), List.of());
                                    var posicion = posiciones.get(camion.id());
                                    return new Camion(
                                            camion.id(),
                                            camion.patente(),
                                            entregas.stream()
                                                    .filter(e -> e.donaciones() != null)
                                                    .flatMap(e -> e.donaciones().stream())
                                                    .map(d -> "Donación #" + d.donacionId())
                                                    .distinct()
                                                    .sorted()
                                                    .toList(),
                                            entregas.stream()
                                                    .filter(
                                                            e ->
                                                                    e.entidad() != null
                                                                            && e.entidad()
                                                                                            .idExterno()
                                                                                    != null)
                                                    .map(e -> e.entidad().idExterno())
                                                    .distinct()
                                                    .sorted()
                                                    .toList(),
                                            posicion == null ? null : posicion.latitud(),
                                            posicion == null ? null : posicion.longitud(),
                                            posicion == null ? null : posicion.timestamp());
                                })
                        .toList();
        int activas = porCamion.values().stream().mapToInt(List::size).sum();
        return new SeguimientoMapaDTO(
                camiones, List.copyOf(destinos.values()), activas, true, avisos, null);
    }

    private static Ubicacion masReciente(Ubicacion a, Ubicacion b) {
        if (a.timestamp() == null) return b;
        return b.timestamp() != null && b.timestamp().isAfter(a.timestamp()) ? b : a;
    }
}
