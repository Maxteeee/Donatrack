package ar.edu.utn.frba.ddsi.frontend.services;

import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EntregaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.MapaEntregasDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.MapaEntregasDTO.*;
import java.util.*;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class MapaEntregasService {
    private final DonacionesRestClient donaciones;

    public MapaEntregasService(DonacionesRestClient donaciones) {
        this.donaciones = donaciones;
    }

    private record Clave(Long entidadId, Double latitud, Double longitud) {}

    public MapaEntregasDTO construir(List<EntregaDTO> entregas, boolean disponible) {
        Map<Long, Donacion> detalles = new HashMap<>();
        var ids =
                entregas.stream()
                        .flatMap(e -> e.donacionIds().stream())
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList();
        try {
            if (!ids.isEmpty())
                donaciones.obtenerDetallesMapa(ids).forEach(d -> detalles.put(d.id(), d));
        } catch (RuntimeException ex) {
            LoggerFactory.getLogger(getClass())
                    .warn("No se pudieron obtener los detalles del mapa: {}", ex.getMessage());
        }
        Map<Clave, List<EntregaDTO>> grupos = new LinkedHashMap<>();
        int omitidas = 0;
        for (var entrega : entregas) {
            if (entrega.entidadId() == null
                    || !coordenada(entrega.latitud(), 90)
                    || !coordenada(entrega.longitud(), 180)) {
                omitidas++;
                continue;
            }
            grupos.computeIfAbsent(
                            new Clave(entrega.entidadId(), entrega.latitud(), entrega.longitud()),
                            k -> new ArrayList<>())
                    .add(entrega);
        }
        var destinos =
                grupos.values().stream()
                        .map(
                                grupo -> {
                                    var primera = grupo.getFirst();
                                    var items =
                                            grupo.stream()
                                                    .map(e -> detalleEntrega(e, detalles))
                                                    .toList();
                                    return new Destino(
                                            primera.entidadId(),
                                            primera.entidad(),
                                            primera.direccion(),
                                            primera.latitud(),
                                            primera.longitud(),
                                            items);
                                })
                        .toList();
        return new MapaEntregasDTO(destinos, omitidas, disponible);
    }

    private Entrega detalleEntrega(EntregaDTO entrega, Map<Long, Donacion> detalles) {
        var ids = entrega.donacionIds().stream().distinct().toList();
        var donaciones = ids.stream().filter(detalles::containsKey).map(detalles::get).toList();
        boolean completo = !ids.isEmpty() && ids.stream().allMatch(detalles::containsKey);
        return new Entrega(
                entrega.id(), entrega.cantidadDonaciones(), entrega.fotos(), donaciones, completo);
    }

    private boolean coordenada(Double valor, int limite) {
        return valor != null && Double.isFinite(valor) && Math.abs(valor) <= limite;
    }
}
