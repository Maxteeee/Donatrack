package ar.edu.utn.frba.ddsi.logisticaservice.services;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.*;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.*;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class SeguimientoService {
    private final EntregaRepository entregas;
    private final CamionRepository camiones;
    private final RutaRepository rutas;
    private final UbicacionRepository ubicaciones;

    public SeguimientoService(
            EntregaRepository entregas,
            CamionRepository camiones,
            RutaRepository rutas,
            UbicacionRepository ubicaciones) {
        this.entregas = entregas;
        this.camiones = camiones;
        this.rutas = rutas;
        this.ubicaciones = ubicaciones;
    }

    public SeguimientoResponseDTO obtener(List<Long> donacionIds) {
        if (donacionIds.isEmpty()) return new SeguimientoResponseDTO(List.of(), List.of());
        Set<Long> propios = new HashSet<>(donacionIds);
        Map<String, Optional<Camion>> cacheCamiones = new HashMap<>();
        Map<String, Optional<Ruta>> cacheRutas = new HashMap<>();
        Map<String, Optional<Ubicacion>> cacheUbicaciones = new HashMap<>();
        List<String> avisos = new ArrayList<>();
        List<EntregaSeguimientoDTO> resultado = new ArrayList<>();

        for (Entrega entrega : entregas.buscarEnTrasladoPorDonaciones(donacionIds)) {
            if (entrega.getEstado() != EstadoEntrega.EN_TRASLADO || entrega.getCamionId() == null)
                continue;
            var camion =
                    cacheCamiones
                            .computeIfAbsent(entrega.getCamionId(), camiones::findById)
                            .orElse(null);
            if (camion == null || camion.getRutaActualId() == null) continue;
            var ruta =
                    cacheRutas
                            .computeIfAbsent(camion.getRutaActualId(), rutas::buscarPorId)
                            .orElse(null);
            if (ruta == null
                    || !Objects.equals(ruta.getCamionId(), camion.getId())
                    || ruta.getParadas() == null
                    || ruta.getParadas().stream()
                            .noneMatch(p -> Objects.equals(p.getEntregaId(), entrega.getId())))
                continue;
            var ids =
                    entrega.getDonaciones().stream()
                            .map(Donacion::getDonacionId)
                            .filter(propios::contains)
                            .distinct()
                            .sorted()
                            .toList();
            if (ids.isEmpty()) continue;
            var entidad = entrega.getEntidad();
            if (entidad == null || entidad.getIdExterno() == null) {
                avisos.add(
                        "La entrega "
                                + entrega.getId()
                                + " no tiene una entidad de destino identificable.");
                continue;
            }
            var direccion = entidad.getDireccion();
            var posicion =
                    cacheUbicaciones
                            .computeIfAbsent(camion.getId(), ubicaciones::findByCamionId)
                            .map(
                                    u ->
                                            new UbicacionDTO(
                                                    u.getCamionId(),
                                                    u.getLatitud(),
                                                    u.getLongitud(),
                                                    u.getTimestamp()))
                            .orElse(null);
            resultado.add(
                    new EntregaSeguimientoDTO(
                            entrega.getId(),
                            ids,
                            entidad.getIdExterno(),
                            direccion == null ? null : direccion.direccionTexto(),
                            direccion == null ? null : direccion.latitud(),
                            direccion == null ? null : direccion.longitud(),
                            camion.getId(),
                            camion.getPatente(),
                            ruta.getId(),
                            posicion));
        }

        Set<Long> ambiguos =
                resultado.stream()
                        .flatMap(e -> e.donacionIds().stream())
                        .collect(Collectors.groupingBy(id -> id, Collectors.counting()))
                        .entrySet()
                        .stream()
                        .filter(e -> e.getValue() > 1)
                        .map(Map.Entry::getKey)
                        .collect(Collectors.toSet());
        if (!ambiguos.isEmpty()) {
            avisos.add(
                    "Hay donaciones asociadas a varias entregas activas: "
                            + ambiguos.stream().sorted().toList()
                            + ". No se muestran esas asociaciones.");
            resultado =
                    resultado.stream()
                            .map(
                                    e ->
                                            new EntregaSeguimientoDTO(
                                                    e.id(),
                                                    e.donacionIds().stream()
                                                            .filter(id -> !ambiguos.contains(id))
                                                            .toList(),
                                                    e.entidadId(),
                                                    e.direccion(),
                                                    e.latitudDestino(),
                                                    e.longitudDestino(),
                                                    e.camionId(),
                                                    e.patente(),
                                                    e.rutaId(),
                                                    e.ubicacion()))
                            .filter(e -> !e.donacionIds().isEmpty())
                            .toList();
        }
        return new SeguimientoResponseDTO(
                resultado.stream().sorted(Comparator.comparing(EntregaSeguimientoDTO::id)).toList(),
                avisos);
    }
}
