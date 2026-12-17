package ar.edu.utn.frba.ddsi.logisticaservice.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.request.PlanRouteRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Camion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Direccion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Donacion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Entrega;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.services.ports.RoutingPort;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RutaServiceTest {

    private final EntregaService entregaService = mock(EntregaService.class);
    private final EntregaRepository entregaRepository = mock(EntregaRepository.class);
    private final CamionRepository camionRepository = mock(CamionRepository.class);
    private final RoutingPort routingPort = mock(RoutingPort.class);
    private final RutaService servicio =
            new RutaService(
                    mock(RutaRepository.class),
                    entregaService,
                    entregaRepository,
                    camionRepository,
                    routingPort);

    @Test
    void planificarEnviaSoloCamionesSinRutaActiva() {
        Entrega entrega = entregaPendiente();
        Camion enTraslado = camion("demo-camion-1", "demo-ruta-1");
        Camion planificado = camion("demo-camion-2", "demo-ruta-2");
        Camion disponible = camion("demo-camion-3", null);
        when(entregaRepository.obtenerPorEstado(EstadoEntrega.PENDIENTE))
                .thenReturn(List.of(entrega));
        when(camionRepository.findAll()).thenReturn(List.of(enTraslado, planificado, disponible));

        servicio.planificarRutasDelDiaSiguiente();

        ArgumentCaptor<PlanRouteRequestDTO> request =
                ArgumentCaptor.forClass(PlanRouteRequestDTO.class);
        verify(routingPort).planificar(request.capture());
        assertEquals(1, request.getValue().trucks().size());
        assertEquals("demo-camion-3", request.getValue().trucks().getFirst().truckId());
        assertEquals("11", request.getValue().deliveries().getFirst().deliveryCode());
        assertEquals("demo-ruta-1", enTraslado.getRutaActualId());
        assertEquals("demo-ruta-2", planificado.getRutaActualId());
    }

    @Test
    void planificarSinCamionesDisponiblesNoLlamaAlProveedor() {
        when(entregaRepository.obtenerPorEstado(EstadoEntrega.PENDIENTE))
                .thenReturn(List.of(entregaPendiente()));
        when(camionRepository.findAll())
                .thenReturn(List.of(camion("demo-camion-1", "demo-ruta-1")));

        servicio.planificarRutasDelDiaSiguiente();

        verifyNoInteractions(routingPort);
    }

    @Test
    void planificarSinEntregasNoLlamaAlProveedor() {
        when(entregaRepository.obtenerPorEstado(EstadoEntrega.PENDIENTE)).thenReturn(List.of());

        servicio.planificarRutasDelDiaSiguiente();

        verify(entregaService).crearEntregasDesdeDonacionesAsignadas();
        verifyNoInteractions(camionRepository, routingPort);
    }

    private Camion camion(String id, String rutaId) {
        Camion camion = new Camion("AF 321 CD", 18.0, 2.8, 3500.0);
        camion.setId(id);
        camion.setRutaActualId(rutaId);
        return camion;
    }

    private Entrega entregaPendiente() {
        Entrega entrega = new Entrega();
        entrega.setId(11L);
        entrega.setEstado(EstadoEntrega.PENDIENTE);
        entrega.setEntidad(
                new EntidadBeneficiaria(
                        1L, new Direccion(-34.6374, -58.4036, "Av. Caseros 2850, CABA")));
        Donacion donacion = new Donacion();
        donacion.setDonacionId(11L);
        donacion.setPesoKg(25.0);
        donacion.setVolumenM3(0.1);
        entrega.setDonaciones(List.of(donacion));
        return entrega;
    }
}
