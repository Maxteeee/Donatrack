package ar.edu.utn.frba.ddsi.logisticaservice.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.request.PlanRouteRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.NotFoundException;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Camion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Entrega;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ruta;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.services.ports.RoutingPort;
import ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper.RoutingMapper;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RutaService {

    private final RutaRepository rutaRepository;
    private final EntregaService entregaService;
    private final EntregaRepository entregaRepository;
    private final CamionRepository camionRepository;
    private final RoutingPort routingPort;

    public RutaService(
            RutaRepository rutaRepository,
            EntregaService entregaService,
            EntregaRepository entregaRepository,
            CamionRepository camionRepository,
            RoutingPort routingPort) {
        this.rutaRepository = rutaRepository;
        this.entregaService = entregaService;
        this.entregaRepository = entregaRepository;
        this.camionRepository = camionRepository;
        this.routingPort = routingPort;
    }

    // CU activado por el planificador.
    public void planificarRutasDelDiaSiguiente() {

        // 1) Crear entregas nuevas desde donaciones
        entregaService.crearEntregasDesdeDonacionesAsignadas();

        // 2) Obtener entregas pendientes
        List<Entrega> entregas = entregaRepository.obtenerPorEstado(EstadoEntrega.PENDIENTE);

        if (entregas.isEmpty()) {
            return;
        }

        // 3) Obtener camiones disponibles
        List<Camion> camiones =
                camionRepository.findAll().stream()
                        .filter(camion -> camion.getRutaActualId() == null)
                        .toList();
        if (camiones.isEmpty()) {
            log.warn("No hay camiones disponibles para planificar las entregas pendientes");
            return;
        }

        // 4) Armar lotes
        List<List<Entrega>> lotesEntregas = dividirEnLotes(entregas, 100);
        List<List<Camion>> lotesCamiones = dividirEnLotes(camiones, 10);

        // 5) Llamar al proveedor externo
        for (int i = 0; i < lotesEntregas.size(); i++) {

            List<Entrega> loteEntregas = lotesEntregas.get(i);

            if (i >= lotesCamiones.size() || lotesCamiones.get(i).isEmpty()) {
                log.warn("No hay camiones suficientes para planificar: lote={}", i + 1);
                break;
            }

            List<Camion> loteCamiones = lotesCamiones.get(i);

            try {

                PlanRouteRequestDTO request = RoutingMapper.toDto(loteCamiones, loteEntregas);

                routingPort.planificar(request);
                LogNegocio.info(
                        log,
                        "Planificación solicitada al proveedor: lote={}, entregas={}, camiones={}",
                        i + 1,
                        loteEntregas.size(),
                        loteCamiones.size());

            } catch (Exception e) {
                log.error("Planificación de lote fallida: lote={}", i + 1, e);
            }
        }
    }

    private <T> List<List<T>> dividirEnLotes(List<T> lista, int tamanioLote) {
        List<List<T>> lotes = new ArrayList<>();

        for (int i = 0; i < lista.size(); i += tamanioLote) {
            int fin = Math.min(i + tamanioLote, lista.size());
            lotes.add(lista.subList(i, fin));
        }

        return lotes;
    }

    public List<Ruta> obtenerTodas() {
        return rutaRepository.obtenerTodas();
    }

    public Ruta buscarPorId(String id) {
        return rutaRepository
                .buscarPorId(id)
                .orElseThrow(() -> new NotFoundException("Ruta no encontrada con id: " + id));
    }

    public void eliminarPorId(String id) {
        rutaRepository
                .buscarPorId(id)
                .orElseThrow(() -> new NotFoundException("Ruta no encontrada con id: " + id));
        rutaRepository.eliminarPorId(id);
    }
}
