package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Necesidades.EtapaNecesidadMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Necesidades.NecesidadesMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Necesidades.PeriodoMapper;
import ar.edu.utn.frba.ddsi.donaciones.controllers.NecesidadesController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.advice.GlobalExceptionHandler;
import ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades.ActualizarNecesidadRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.EstadoPropuesta;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Entregada;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadesRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.PropuestasRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class NecesidadesServiceActualizarTest {
    private static final String MENSAJE =
            "No se puede modificar la cantidad de una necesidad extraordinaria. Para solicitar una cantidad diferente, creá una nueva necesidad.";
    private final NecesidadesRepository necesidades = mock(NecesidadesRepository.class);
    private final PropuestasRepository propuestas = mock(PropuestasRepository.class);
    private final NecesidadesService service =
            new NecesidadesService(
                    null,
                    new NecesidadesMapper(mock(EtapaNecesidadMapper.class)),
                    new PeriodoMapper(),
                    necesidades,
                    propuestas,
                    null);

    @ParameterizedTest
    @CsvSource({"0,10", "3,10", "0,1", "3,1"})
    void extraordinariaRechazaAumentarOReducirCantidadSinModificarDatos(
            double recibida, double nuevaCantidad) {
        Necesidad necesidad = necesidad(TipoNecesidad.EXTRAORDINARIA, recibida);
        var error =
                assertThrows(
                        BusinessRuleException.class,
                        () ->
                                service.actualizar(
                                        7L,
                                        new ActualizarNecesidadRequestDTO(
                                                "Descripción nueva", null, nuevaCantidad)));
        assertEquals(MENSAJE, error.getMessage());
        assertEquals(3, necesidad.getCantidadSolicitada());
        assertEquals(3, necesidad.getEtapaActual().getCantidadObjetivo());
        assertEquals("Arroz", necesidad.getDescripcion());
        assertEquals(recibida, necesidad.getEtapaActual().getCantidadRecibida());
        verify(necesidades, never()).guardar(any());
        verifyNoInteractions(propuestas);
    }

    @ParameterizedTest
    @CsvSource({"0", "3"})
    void extraordinariaPermiteEditarDescripcionConservandoLaCantidad(double recibida) {
        Necesidad necesidad = necesidad(TipoNecesidad.EXTRAORDINARIA, recibida);
        var respuesta =
                service.actualizar(
                        7L, new ActualizarNecesidadRequestDTO("Arroz para el comedor", null, 3.0));
        assertEquals("Arroz para el comedor", respuesta.descripcion());
        assertEquals(3, respuesta.cantidadSolicitada());
        assertEquals(3, necesidad.getEtapaActual().getCantidadObjetivo());
        verify(necesidades).guardar(necesidad);
    }

    @Test
    void extraordinariaPermiteEditarDescripcionSinEnviarCantidad() {
        Necesidad necesidad = necesidad(TipoNecesidad.EXTRAORDINARIA, 0);
        service.actualizar(7L, new ActualizarNecesidadRequestDTO("Arroz integral", null, null));
        assertEquals("Arroz integral", necesidad.getDescripcion());
        assertEquals(3, necesidad.getCantidadSolicitada());
    }

    @Test
    void recurrenteGuardaCantidadParaLaSiguienteEtapaSinReabrirLaActual() {
        Necesidad necesidad = necesidad(TipoNecesidad.RECURRENTE, 3);
        service.actualizar(7L, new ActualizarNecesidadRequestDTO("Arroz", null, 10.0));
        assertEquals(10, necesidad.getCantidadSolicitada());
        assertEquals(3, necesidad.getEtapaActual().getCantidadObjetivo());
        assertTrue(necesidad.estaSatisfecha());
        assertFalse(necesidad.admiteNuevasAsignaciones());
        when(necesidades.buscarRecurrentes()).thenReturn(List.of(necesidad));
        service.crearEtapas();
        assertEquals(2, necesidad.getEtapas().size());
        assertEquals(3, necesidad.getEtapas().getFirst().getCantidadObjetivo());
        assertEquals(3, necesidad.getEtapas().getFirst().getCantidadRecibida());
        assertEquals(10, necesidad.getEtapaActual().getCantidadObjetivo());
        assertEquals(0, necesidad.getEtapaActual().getCantidadRecibida());
        assertTrue(necesidad.admiteNuevasAsignaciones());
    }

    @Test
    void patchDevuelve422ConMensajeParaCrearOtraNecesidad() throws Exception {
        necesidad(TipoNecesidad.EXTRAORDINARIA, 3);
        MockMvcBuilders.standaloneSetup(new NecesidadesController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(
                        patch("/necesidades/7")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"descripcion\":\"Arroz\",\"cantidadSolicitada\":10}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.error").value("business_rule_violation"))
                .andExpect(jsonPath("$.message").value(MENSAJE));
        verify(necesidades, never()).guardar(any());
        verifyNoInteractions(propuestas);
    }

    private Necesidad necesidad(TipoNecesidad tipo, double recibida) {
        var sub =
                new SubCategoria(
                        "Arroz",
                        new Categoria("Alimentos"),
                        TipoBien.SIMPLE,
                        UnidadMedida.KILOGRAMOS);
        var necesidad =
                new Necesidad(
                        tipo,
                        tipo == TipoNecesidad.RECURRENTE
                                ? new Periodo(TipoPeriodo.SEMANA, 1)
                                : null,
                        "Arroz",
                        sub,
                        3,
                        LocalDate.now().minusWeeks(1));
        necesidad.setId(7L);
        if (recibida > 0) {
            var donacion = mock(DonacionSegmentada.class);
            when(donacion.getCantidadTotal()).thenReturn(recibida);
            when(donacion.getEstadoActual()).thenReturn(new Entregada());
            necesidad.nuevaDonacion(donacion);
        }
        when(necesidades.buscarPorId(7L)).thenReturn(Optional.of(necesidad));
        when(propuestas.buscarPropuestas(EstadoPropuesta.VALIDA)).thenReturn(List.of());
        return necesidad;
    }
}
