package ar.edu.utn.frba.ddsi.logisticaservice.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.CamionRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.BusinessRuleException;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Camion;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.UbicacionRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.simulator.CamionSimulador;
import ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper.CamionMapper;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CamionServiceTest {

    private final CamionRepository camionRepository = mock(CamionRepository.class);
    private final CamionMapper camionMapper = mock(CamionMapper.class);
    private final CamionService servicio =
            new CamionService(
                    camionRepository,
                    mock(RutaRepository.class),
                    camionMapper,
                    mock(CamionSimulador.class),
                    mock(EntregaService.class),
                    mock(UbicacionRepository.class));

    @Test
    void modificarCamionActualizaChoferAsignado() {
        Camion camion = camion("camion-1");
        when(camionRepository.findById("camion-1")).thenReturn(Optional.of(camion));
        when(camionRepository.findByChoferId("chofer-1")).thenReturn(Optional.empty());
        when(camionRepository.save(camion)).thenReturn(camion);

        servicio.modificarCamion(
                "camion-1", new CamionRequestDTO("AA123BB", 10.0, 2.0, 500.0, "chofer-1"));

        assertEquals("chofer-1", camion.getChoferId());
    }

    @Test
    void noPermiteAsignarUnChoferQueYaTieneOtroCamion() {
        Camion camion = camion("camion-1");
        Camion otroCamion = camion("camion-2");
        otroCamion.setChoferId("chofer-1");
        when(camionRepository.findById("camion-1")).thenReturn(Optional.of(camion));
        when(camionRepository.findByChoferId("chofer-1")).thenReturn(Optional.of(otroCamion));

        assertThrows(
                BusinessRuleException.class,
                () ->
                        servicio.modificarCamion(
                                "camion-1",
                                new CamionRequestDTO("AA123BB", 10.0, 2.0, 500.0, "chofer-1")));
    }

    private Camion camion(String id) {
        Camion camion = new Camion("AA123BB", 10.0, 2.0, 500.0);
        camion.setId(id);
        return camion;
    }
}
