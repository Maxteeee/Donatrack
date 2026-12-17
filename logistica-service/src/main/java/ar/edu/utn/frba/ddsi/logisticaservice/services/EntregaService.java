package ar.edu.utn.frba.ddsi.logisticaservice.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.RouteResultDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.StopDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.UnassignedDeliveryDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.ActualizarEstadoDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.EntregaEntregadaDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.BusinessRuleException;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.NotFoundException;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.*;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.services.ports.DonacionesPort;
import ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper.DonacionMapper;
import ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper.ParadaMapper;
import java.util.*;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@AllArgsConstructor
public class EntregaService {

    private final DonacionesPort donacionesPort;
    private final EntregaRepository entregaRepository;
    private final NotificacionService notificacionService;

    public void crearEntregasDesdeDonacionesAsignadas() {

        // obtenemos todas las donaciones asignadas
        List<Donacion> donaciones =
                donacionesPort.obtenerDonacionesAsignadas().stream()
                        .map(DonacionMapper::fromDTO)
                        .toList();

        // agrupamos por entidad
        Map<Long, List<Donacion>> donacionesPorEntidad =
                donaciones.stream()
                        .collect(
                                Collectors.groupingBy(
                                        donacion ->
                                                donacion.getEntidadBeneficiaria().getIdExterno()));

        Map<Long, List<Entrega>> pendientesPorEntidad =
                entregaRepository.obtenerPorEstado(EstadoEntrega.PENDIENTE).stream()
                        .collect(Collectors.groupingBy(e -> e.getEntidad().getIdExterno()));

        donacionesPorEntidad.forEach(
                (idEntidad, donacionesEntidad) -> {
                    EntidadBeneficiaria entidad =
                            donacionesEntidad.getFirst().getEntidadBeneficiaria();

                    List<Entrega> pendientes =
                            pendientesPorEntidad.getOrDefault(idEntidad, List.of());
                    Entrega entrega =
                            pendientes.isEmpty()
                                    ? new Entrega(entidad, donacionesEntidad)
                                    : pendientes.getFirst();
                    entrega.setDonaciones(donacionesEntidad);
                    entregaRepository.guardar(entrega);
                    log.debug(
                            "Entrega sincronizada: entregaId={}, estado={}",
                            entrega.getId(),
                            entrega.getEstado());
                    // Una única entrega por destino evita planificar dos veces el mismo aporte.
                    for (int i = 1; i < pendientes.size(); i++) {
                        entregaRepository.eliminarPorId(pendientes.get(i).getId());
                    }
                });

        pendientesPorEntidad.forEach(
                (entidadId, pendientes) -> {
                    if (!donacionesPorEntidad.containsKey(entidadId)) {
                        pendientes.forEach(e -> entregaRepository.eliminarPorId(e.getId()));
                    }
                });
    }

    public List<Parada> construirParadas(List<StopDTO> stops) {

        List<Parada> paradasArmadas = new ArrayList<>();

        for (StopDTO stop : stops) {

            Entrega entregaReal =
                    entregaRepository
                            .buscarPorId(stop.deliveryCode())
                            .orElseThrow(
                                    () ->
                                            new IllegalArgumentException(
                                                    "No se encontró la entrega asignada por el ruteador: "
                                                            + stop.deliveryCode()));

            Parada nuevaParada = ParadaMapper.construirParadaSinEntrega(stop);

            nuevaParada.setEntregaId(entregaReal.getId());
            paradasArmadas.add(nuevaParada);
        }

        return paradasArmadas;
    }

    public void marcarEntregasComoPlanificadas(RouteResultDTO route) {
        List<Entrega> entregas =
                route.stops().stream()
                        .map(StopDTO::deliveryCode)
                        .distinct()
                        .map(
                                id ->
                                        entregaRepository
                                                .buscarPorId(id)
                                                .orElseThrow(
                                                        () ->
                                                                new NotFoundException(
                                                                        "Entrega no encontrada: "
                                                                                + id)))
                        .toList();
        List<Long> ids =
                entregas.stream()
                        .flatMap(e -> e.getDonaciones().stream())
                        .map(Donacion::getDonacionId)
                        .distinct()
                        .toList();
        donacionesPort.cambiarEstadoEnMasa(
                ids, "PLANIFICAR_ENTREGA", "Se planifico la entrega", null, null);

        for (Entrega entrega : entregas) {
            entrega.setEstado(EstadoEntrega.PLANIFICADA);
            entrega.setCamionId(route.truckId());
            entregaRepository.guardar(entrega);
            LogNegocio.info(
                    log,
                    "Entrega actualizada: entregaId={}, estado={}",
                    entrega.getId(),
                    entrega.getEstado());
        }
    }

    public void procesarEntregasNoAsignadas(List<UnassignedDeliveryDTO> unassignedDeliveries) {

        if (unassignedDeliveries == null || unassignedDeliveries.isEmpty()) {
            return;
        }

        for (UnassignedDeliveryDTO unassigned : unassignedDeliveries) {

            // No cambiamos el estado, la dejamos PENDIENTE para que el scheduler la agarre prox
            // iteracccion
            log.warn(
                    "La entrega {} no pudo ser asignada en este lote. Motivo del proveedor: {}. "
                            + "Se reintentará en la próxima ejecución del scheduler.",
                    unassigned.deliveryCode(),
                    unassigned.reason());
        }
    }

    public List<Entrega> obtenerTodas() {
        return entregaRepository.obtenerTodas();
    }

    /**
     * Entregas ya confirmadas, con los datos justos para la landing pública. Solo lectura anónima.
     */
    public List<EntregaEntregadaDTO> obtenerEntregadas() {
        return entregaRepository.obtenerPorEstado(EstadoEntrega.ENTREGADA).stream()
                .map(EntregaService::aEntregadaDTO)
                .toList();
    }

    private static EntregaEntregadaDTO aEntregadaDTO(Entrega entrega) {
        EntidadBeneficiaria entidad = entrega.getEntidad();
        Direccion direccion = entidad == null ? null : entidad.getDireccion();
        return new EntregaEntregadaDTO(
                entrega.getId(),
                entidad == null ? null : entidad.getIdExterno(),
                direccion == null ? null : direccion.direccionTexto(),
                direccion == null ? null : direccion.latitud(),
                direccion == null ? null : direccion.longitud(),
                entrega.getFotos() == null ? List.of() : List.copyOf(entrega.getFotos()),
                entrega.getDonaciones() == null ? 0 : entrega.getDonaciones().size(),
                entrega.getDonaciones() == null
                        ? List.of()
                        : entrega.getDonaciones().stream()
                                .map(
                                        ar.edu.utn.frba.ddsi.logisticaservice.models.entities
                                                        .Donacion
                                                ::getDonacionId)
                                .filter(java.util.Objects::nonNull)
                                .distinct()
                                .toList());
    }

    public Entrega buscarPorId(Long id) {
        return entregaRepository
                .buscarPorId(id)
                .orElseThrow(() -> new NotFoundException("Entrega no encontrada con id:" + id));
    }

    public void eliminarPorId(Long id) {
        entregaRepository
                .buscarPorId(id)
                .orElseThrow(() -> new NotFoundException("Entrega no encontrada con id: " + id));
        entregaRepository.eliminarPorId(id);
    }

    public void cargarFotosEntrega(Long entregaId, List<String> urlsFotos) {
        Entrega entrega = buscarPorId(entregaId);

        if (entrega.getEstado() != EstadoEntrega.ENTREGADA) {
            throw new BusinessRuleException(
                    "Solo se pueden cargar fotos de entregas ya confirmadas");
        }

        urlsFotos.forEach(entrega::agregarFoto);
        entregaRepository.guardar(entrega);
        LogNegocio.info(
                log,
                "Fotos de entrega registradas: entregaId={}, cantidad={}",
                entregaId,
                urlsFotos.size());
    }

    public void confirmarRecepcion(Long entregaId) {

        Entrega entrega = buscarPorId(entregaId);
        // Valida la transición en memoria; se guarda recién cuando Donaciones aceptó el cambio,
        // así una falla de Donaciones no deja la entrega ENTREGADA con las donaciones EN_TRASLADO.
        entrega.marcarComoEntregada();

        Long entidadIdLong = entrega.getEntidad().getIdExterno();

        // Extraemos todos los IDs de las donaciones
        List<Long> donacionIds =
                entrega.getDonaciones().stream().map(Donacion::getDonacionId).toList();

        donacionesPort.cambiarEstadoEnMasa(
                donacionIds,
                "ENTREGAR",
                "Confirmado por entidad beneficiaria",
                null,
                entidadIdLong);

        entregaRepository.guardar(entrega);
        LogNegocio.info(
                log,
                "Entrega actualizada: entregaId={}, estado={}",
                entrega.getId(),
                entrega.getEstado());

        notificarSinRevertir(
                entrega, () -> notificacionService.notificarRealizadaConExito(entrega));
    }

    public void reportarNoRecibida(Long entregaId) {
        reportarNoRecibida(entregaId, null);
    }

    public void reportarNoRecibida(Long entregaId, String motivo) {

        String motivoFalla =
                motivo == null || motivo.isBlank()
                        ? "La entidad beneficiaria informa que no recibió la entrega"
                        : motivo.trim();

        Entrega entrega = buscarPorId(entregaId);
        // Mismo orden que confirmarRecepcion: primero Donaciones, después la entrega.
        entrega.marcarComoNoRecibida();

        Long entidadIdLong = entrega.getEntidad().getIdExterno();

        // Extraemos todos los IDs de las donaciones
        List<Long> donacionIds =
                entrega.getDonaciones().stream().map(Donacion::getDonacionId).toList();

        donacionesPort.cambiarEstadoEnMasa(
                donacionIds, "FALLAR_ENTREGA", motivoFalla, null, entidadIdLong);

        entregaRepository.guardar(entrega);
        LogNegocio.info(
                log,
                "Entrega actualizada: entregaId={}, estado={}",
                entrega.getId(),
                entrega.getEstado());

        notificarSinRevertir(
                entrega, () -> notificacionService.notificarNoSatisfactoria(entrega, motivoFalla));
    }

    // El cambio de estado ya quedó guardado en ambos servicios: si falla el aviso, no se le
    // informa un error a la entidad por una operación que se completó.
    private void notificarSinRevertir(Entrega entrega, Runnable aviso) {
        try {
            aviso.run();
        } catch (RuntimeException e) {
            log.warn(
                    "No se pudo emitir la notificación de la entrega: entregaId={}, estado={}",
                    entrega.getId(),
                    entrega.getEstado(),
                    e);
        }
    }

    public void reintegrarADeposito(Long entregaId) {

        Entrega entrega = buscarPorId(entregaId);

        Long entidadIdLong = entrega.getEntidad().getIdExterno();

        // Extraemos todos los IDs de las donaciones
        List<Long> donacionIds =
                entrega.getDonaciones().stream().map(Donacion::getDonacionId).toList();

        donacionesPort.cambiarEstadoEnMasa(
                donacionIds,
                "REASIGNAR_POR_FALLO",
                "La donación vuelve a quedar asignada para una nueva planificación",
                null,
                entidadIdLong);

        entrega.volverAPendiente();
        entregaRepository.guardar(entrega);
        LogNegocio.info(
                log,
                "Entrega actualizada: entregaId={}, estado={}",
                entrega.getId(),
                entrega.getEstado());
    }

    public void finalizarEntregasDeRuta(Ruta ruta) {

        for (Parada parada : ruta.getParadas()) {

            Entrega entrega =
                    entregaRepository
                            .buscarPorId(parada.getEntregaId())
                            .orElseThrow(
                                    () ->
                                            new NotFoundException(
                                                    "Entrega no encontrada con id: "
                                                            + parada.getEntregaId()));

            if (entrega.getEstado() == EstadoEntrega.EN_TRASLADO) {
                entrega.setEstado(EstadoEntrega.PENDIENTE);
                entregaRepository.guardar(entrega);
                LogNegocio.info(
                        log,
                        "Entrega actualizada: entregaId={}, estado={}",
                        entrega.getId(),
                        entrega.getEstado());
            } else if (entrega.getEstado() == EstadoEntrega.NO_RECIBIDA) {
                reintegrarADeposito(entrega.getId());
            } else {
                entregaRepository.guardar(entrega);
            }
        }
    }

    public void iniciarTrasladoDeEntregas(Ruta ruta) {

        List<Entrega> entregas =
                ruta.getParadas().stream()
                        .map(
                                parada ->
                                        entregaRepository
                                                .buscarPorId(parada.getEntregaId())
                                                .orElseThrow(
                                                        () ->
                                                                new NotFoundException(
                                                                        "Entrega no encontrada con id: "
                                                                                + parada
                                                                                        .getEntregaId())))
                        .toList();

        entregas.forEach(Entrega::validarInicioTraslado);

        entregas.stream()
                .flatMap(entrega -> entrega.getDonaciones().stream())
                .forEach(
                        donacion -> {
                            ActualizarEstadoDonacionRequestDTO request =
                                    new ActualizarEstadoDonacionRequestDTO(
                                            "INICIAR_TRASLADO",
                                            "Inicio de ruta de camión",
                                            null,
                                            null);
                            donacionesPort.cambiarEstado(donacion.getDonacionId(), request);
                        });

        entregas.forEach(
                entrega -> {
                    entrega.iniciarTraslado();
                    entregaRepository.guardar(entrega);
                    LogNegocio.info(
                            log,
                            "Entrega actualizada: entregaId={}, estado={}",
                            entrega.getId(),
                            entrega.getEstado());
                    notificacionService.notificarInicioDeRuta(entrega);
                });
    }
}
