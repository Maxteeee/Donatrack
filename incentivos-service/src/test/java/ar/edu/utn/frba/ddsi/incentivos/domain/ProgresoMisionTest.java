package ar.edu.utn.frba.ddsi.incentivos.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.EventoIncentivo;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.ProgresoMision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.CriterioDeEvaluacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.EstadoMision;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProgresoMisionTest {

    private ProgresoMision progreso;
    private Mision misionMock;
    private CriterioDeEvaluacion criterioMock;

    @BeforeEach
    void setUp() {
        misionMock = mock(Mision.class);
        criterioMock = mock(CriterioDeEvaluacion.class);
        when(misionMock.getCriterio()).thenReturn(criterioMock);
        progreso = new ProgresoMision(misionMock);
    }

    @Test
    void progresar_noHaceNadaSiElEventoNoAplicaALaMision() {
        EventoIncentivo eventoMock = mock(EventoIncentivo.class);
        when(misionMock.aplicaA(eventoMock)).thenReturn(false);

        boolean result = progreso.progresar(eventoMock);

        assertFalse(result);
        assertEquals(EstadoMision.PENDIENTE, progreso.getEstado());
    }

    @Test
    void completar_cambiaEstadoACompletadaYAsignaFecha() {
        progreso.completar();

        assertTrue(progreso.estaCompleta());
        assertEquals(EstadoMision.COMPLETADA, progreso.getEstado());
    }
}
