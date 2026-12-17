package ar.edu.utn.frba.ddsi.logisticaservice.services;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.event.UbicacionRegistradaEvent;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.CamionPosicionDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.UbicacionDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.NotFoundException;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ubicacion;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.UbicacionRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper.UbicacionMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class UbicacionService {

    private final UbicacionRepository ubicacionRepository;
    private final CamionService camionService;
    private final UbicacionMapper ubicacionMapper;
    private final ApplicationEventPublisher eventPublisher;

    public void registrarPosicion(String camionId, CamionPosicionDTO posicion) {
        try {
            camionService.obtenerPorId(camionId);
        } catch (Exception e) {
            log.warn("Posición ignorada: camión {} no existe", camionId);
            return;
        }
        Ubicacion ubicacion =
                new Ubicacion(
                        camionId, posicion.latitud(), posicion.longitud(), posicion.timestamp());
        ubicacionRepository.save(ubicacion);
        UbicacionDTO dto = ubicacionMapper.toResponseDTO(ubicacion);
        eventPublisher.publishEvent(new UbicacionRegistradaEvent(dto));
    }

    public UbicacionDTO obtenerUltimaPosicion(String camionId) {
        Ubicacion ubicacion =
                ubicacionRepository
                        .findByCamionId(camionId)
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "No se encontro la ubicacion de ese camion"));
        return ubicacionMapper.toResponseDTO(ubicacion);
    }

    public List<UbicacionDTO> obtenerTodasLasPosiciones() {
        List<Ubicacion> ubicaciones = ubicacionRepository.findAll();
        return ubicacionMapper.toResponseDTOList(ubicaciones);
    }
}
