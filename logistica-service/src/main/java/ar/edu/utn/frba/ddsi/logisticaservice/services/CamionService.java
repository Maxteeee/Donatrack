package ar.edu.utn.frba.ddsi.logisticaservice.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.request.WareHouseDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.CamionRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.CamionResponseDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.*;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.BusinessRuleException;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Camion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Direccion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Parada;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ruta;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.UbicacionRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.simulator.CamionSimulador;
import ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper.CamionMapper;
import ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper.RoutingMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CamionService {

    // Camion.id se mantiene String para compatibilidad con servicio externo de routing
    private final CamionRepository camionRepository;
    private final RutaRepository rutaRepository;
    private final CamionMapper camionMapper;
    private final CamionSimulador camionSimulador;
    private final EntregaService entregaService;
    private final UbicacionRepository ubicacionRepository;

    public void asignarRuta(Camion camion, Ruta ruta) {
        camion.asignarRuta(ruta);
        camionRepository.save(camion);
    }

    public CamionResponseDTO crearCamion(CamionRequestDTO dto) {
        if (camionRepository.existsByPatente(dto.patente())) {
            throw new PatenteDuplicadaException(dto.patente());
        }

        Camion nuevoCamion = camionMapper.toEntity(dto);
        asignarChofer(nuevoCamion, dto.choferId());
        Camion guardado = camionRepository.save(nuevoCamion);
        return camionMapper.toResponseDTO(guardado);
    }

    public List<CamionResponseDTO> obtenerTodos() {
        return camionRepository.findAll().stream().map(camionMapper::toResponseDTO).toList();
    }

    public CamionResponseDTO obtenerPorId(String id) {
        Camion camion = buscarCamionOArrojarExcepcion(id);
        return camionMapper.toResponseDTO(camion);
    }

    public CamionResponseDTO obtenerPorChofer(String choferId) {
        Camion camion =
                camionRepository
                        .findByChoferId(choferId)
                        .orElseThrow(() -> new CamionNotFoundException(choferId));
        return camionMapper.toResponseDTO(camion);
    }

    public CamionResponseDTO modificarCamion(String id, CamionRequestDTO dto) {
        Camion camionExistente = buscarCamionOArrojarExcepcion(id);

        if (!camionExistente.getPatente().equalsIgnoreCase(dto.patente())
                && camionRepository.existsByPatente(dto.patente())) {
            throw new PatenteDuplicadaException(dto.patente());
        }

        camionExistente.actualizarDatos(
                dto.patente(), dto.volumen(), dto.altura(), dto.capacidadCarga());
        asignarChofer(camionExistente, dto.choferId());

        Camion actualizado = camionRepository.save(camionExistente);
        return camionMapper.toResponseDTO(actualizado);
    }

    private void asignarChofer(Camion camion, String choferId) {
        if (choferId == null || choferId.isBlank()) {
            camion.setChoferId(null);
            return;
        }

        camionRepository
                .findByChoferId(choferId)
                .filter(otroCamion -> !Objects.equals(otroCamion.getId(), camion.getId()))
                .ifPresent(
                        otroCamion -> {
                            throw new BusinessRuleException(
                                    "El chofer ya está asignado a otro camión");
                        });
        camion.setChoferId(choferId);
    }

    public void eliminarCamion(String id) {
        Camion camion = buscarCamionOArrojarExcepcion(id);

        if (camion.getRutaActualId() != null) {
            throw new CamionEnRutaException("eliminar");
        }

        camionRepository.deleteById(id);
    }

    private Camion buscarCamionOArrojarExcepcion(String id) {
        return camionRepository.findById(id).orElseThrow(() -> new CamionNotFoundException(id));
    }

    public void iniciarRuta(String camionId) {

        Camion camion = buscarCamionOArrojarExcepcion(camionId);

        if (camion.getRutaActualId() == null) {
            throw new BusinessRuleException("El camión no tiene una ruta asignada para iniciar.");
        }
        if (camion.isRutaIniciada()) {
            throw new BusinessRuleException("La ruta del camión ya fue iniciada.");
        }

        Ruta ruta =
                rutaRepository
                        .buscarPorId(camion.getRutaActualId())
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "Ruta no encontrada con id: "
                                                        + camion.getRutaActualId()));

        entregaService.iniciarTrasladoDeEntregas(ruta);

        camionSimulador.iniciar(camionId, recorrido(camionId, ruta));
        camion.iniciarRutaActual();
        camionRepository.save(camion);
        LogNegocio.info(
                log,
                "Ruta iniciada: rutaId={}, camionId={}, entregas={}",
                ruta.getId(),
                camionId,
                ruta.getParadas().size());
    }

    public void iniciarRutaDeChofer(String choferId) {
        Camion camion =
                camionRepository
                        .findByChoferId(choferId)
                        .orElseThrow(() -> new CamionNotFoundException(choferId));
        iniciarRuta(camion.getId());
    }

    private List<double[]> recorrido(String camionId, Ruta ruta) {
        List<double[]> puntos = new ArrayList<>();
        ubicacionRepository
                .findByCamionId(camionId)
                .ifPresentOrElse(
                        ubicacion ->
                                puntos.add(
                                        new double[] {
                                            ubicacion.getLatitud(), ubicacion.getLongitud()
                                        }),
                        () -> {
                            WareHouseDTO deposito = RoutingMapper.buildWarehouse();
                            puntos.add(new double[] {deposito.latitude(), deposito.longitude()});
                        });
        for (Parada parada : ruta.getParadas()) {
            Direccion destino =
                    entregaService.buscarPorId(parada.getEntregaId()).getEntidad().getDireccion();
            puntos.add(new double[] {destino.latitud(), destino.longitud()});
        }
        return puntos;
    }

    public void FinalizarRuta(String camionId) {
        Camion camion =
                camionRepository
                        .findById(camionId)
                        .orElseThrow(() -> new NotFoundException("Camión no encontrado"));

        if (camion.getRutaActualId() == null) {
            throw new BusinessRuleException("El camión no posee una ruta activa");
        }

        Ruta ruta =
                rutaRepository
                        .buscarPorId(camion.getRutaActualId())
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "Ruta no encontrada con id: "
                                                        + camion.getRutaActualId()));

        // Finalizar GPS
        camionSimulador.detener(camionId);

        entregaService.finalizarEntregasDeRuta(ruta);

        camion.finalizarRutaActual();

        camionRepository.save(camion);
        LogNegocio.info(
                log,
                "Ruta finalizada: rutaId={}, camionId={}, entregas={}",
                ruta.getId(),
                camionId,
                ruta.getParadas().size());
    }
}
