package ar.edu.utn.frba.ddsi.donaciones.domain.asignaciones.algoritmos;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.CandidatoMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Ranking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.prioridadSubatendidos.AlgoritmoPrioridadSubatendidos;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

public class AlgoritmoPrioridadSubatendidosTest {

    @Test
    void priorizaEntidadesConMenosDonaciones() {

        Necesidad necesidad1 = mock(Necesidad.class);
        Necesidad necesidad2 = mock(Necesidad.class);

        EntidadBeneficiaria entidad1 = mock(EntidadBeneficiaria.class);
        EntidadBeneficiaria entidad2 = mock(EntidadBeneficiaria.class);

        when(entidad1.getNecesidades()).thenReturn(List.of(necesidad1));
        when(entidad2.getNecesidades()).thenReturn(List.of(necesidad2));

        when(necesidad1.contarDonacionesDesde(any(LocalDate.class))).thenReturn(1.0);
        when(necesidad2.contarDonacionesDesde(any(LocalDate.class))).thenReturn(10.0);

        AlgoritmoPrioridadSubatendidos algoritmo = new AlgoritmoPrioridadSubatendidos(0.5);

        Ranking ranking =
                algoritmo.rankear(
                        mock(DonacionSegmentada.class),
                        List.of(
                                new CandidatoMatchmaking(necesidad1, entidad1),
                                new CandidatoMatchmaking(necesidad2, entidad2)));

        assertEquals(2, ranking.getEntradas().size());

        assertEquals(entidad1, ranking.getEntradas().getFirst().getEntidadBeneficiaria());
    }

    @Test
    void devuelveNombreCorrecto() {

        AlgoritmoPrioridadSubatendidos algoritmo = new AlgoritmoPrioridadSubatendidos(0.5);

        assertEquals("Prioridad Subatendidos", algoritmo.nombre());
    }

    @Test
    void generaRankingVacioSinCandidatos() {

        AlgoritmoPrioridadSubatendidos algoritmo = new AlgoritmoPrioridadSubatendidos(0.5);

        Ranking ranking = algoritmo.rankear(mock(DonacionSegmentada.class), List.of());

        assertTrue(ranking.getEntradas().isEmpty());
    }
}
