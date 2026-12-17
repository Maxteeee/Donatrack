package ar.edu.utn.frba.ddsi.incentivos.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.EventoIncentivo;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.CriterioDeEvaluacion;
import org.junit.jupiter.api.Test;

class MisionTest {

    @Test
    void estaCompleta_devuelveTrueSiCantidadActualAlcanzaOGanaAlObjetivo() {
        CriterioDeEvaluacion criterioMock = mock(CriterioDeEvaluacion.class);
        Mision mision = new Mision("Nombre", "Desc", 10, null, criterioMock);

        assertTrue(mision.estaCompleta(10));
        assertTrue(mision.estaCompleta(15));
        assertFalse(mision.estaCompleta(9));
    }

    @Test
    void aplicaA_delegaComportamientoAlCriterioConfigurado() {
        CriterioDeEvaluacion criterioMock = mock(CriterioDeEvaluacion.class);
        EventoIncentivo eventoMock = mock(EventoIncentivo.class);
        when(criterioMock.aplicaA(eventoMock)).thenReturn(true);

        Mision mision = new Mision("Nombre", "Desc", 10, null, criterioMock);

        assertTrue(mision.aplicaA(eventoMock));
        verify(criterioMock).aplicaA(eventoMock);
    }
}
