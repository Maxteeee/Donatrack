package ar.edu.utn.frba.ddsi.donaciones.domain.asignaciones;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.VinculadorDonacionesNecesidades;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.AlgoritmoAsignacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica.AlgoritmoCompatibilidadSemantica;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.prioridadSubatendidos.AlgoritmoPrioridadSubatendidos;
import java.util.List;
import org.junit.jupiter.api.Test;

public class VinculadorDonacionesNecesidadesTest {

    @Test
    void noPermiteListaVaciaDeAlgoritmos() {

        assertThrows(
                BusinessRuleException.class, () -> new VinculadorDonacionesNecesidades(List.of()));
    }

    @Test
    void noPermiteAlgoritmosDuplicados() {

        AlgoritmoAsignacion algoritmo = mock(AlgoritmoAsignacion.class);

        VinculadorDonacionesNecesidades vinculador =
                new VinculadorDonacionesNecesidades(List.of(algoritmo));

        assertThrows(BusinessRuleException.class, () -> vinculador.agregarAlgoritmo(algoritmo));
    }

    @Test
    void generaPropuestaConCoincidencias() {

        DonacionSegmentada donacion = mock(DonacionSegmentada.class);
        SubCategoria subCategoria = mock(SubCategoria.class);

        when(donacion.getSubCategoria()).thenReturn(subCategoria);

        Necesidad necesidad = mock(Necesidad.class);
        when(necesidad.esDeSubcategoria(subCategoria)).thenReturn(true);
        when(necesidad.admiteNuevasAsignaciones()).thenReturn(true);

        EntidadBeneficiaria entidad = mock(EntidadBeneficiaria.class);
        when(entidad.getNecesidades()).thenReturn(List.of(necesidad));

        CandidatoMatchmaking candidato = new CandidatoMatchmaking(necesidad, entidad);

        Ranking ranking1 = new Ranking("alg1", List.of(new ElementoRanking(candidato, 1, 0.8)));

        Ranking ranking2 = new Ranking("alg2", List.of(new ElementoRanking(candidato, 1, 0.6)));

        AlgoritmoCompatibilidadSemantica algoritmo1 = mock(AlgoritmoCompatibilidadSemantica.class);

        AlgoritmoPrioridadSubatendidos algoritmo2 = mock(AlgoritmoPrioridadSubatendidos.class);

        when(algoritmo1.rankear(any(), any())).thenReturn(ranking1);
        when(algoritmo2.rankear(any(), any())).thenReturn(ranking2);

        VinculadorDonacionesNecesidades vinculador =
                new VinculadorDonacionesNecesidades(List.of(algoritmo1, algoritmo2));

        PropuestaMatchmaking propuesta = vinculador.aplicarAlgoritmos(donacion, List.of(entidad));

        assertEquals(2, propuesta.getRankings().size());

        assertEquals(1, propuesta.getCoincidencias().size());

        assertEquals(
                entidad,
                propuesta
                        .getCoincidencias()
                        .getFirst()
                        .getCandidatoMatchmaking()
                        .getEntidadBeneficiaria());

        assertEquals(1.4, propuesta.getCoincidencias().getFirst().getPuntajeTotal(), 0.001);
    }

    @Test
    void noGeneraCoincidenciasSiLosRankingsNoCompartenEntidades() {

        DonacionSegmentada donacion = mock(DonacionSegmentada.class);
        SubCategoria subCategoria = mock(SubCategoria.class);

        when(donacion.getSubCategoria()).thenReturn(subCategoria);

        Necesidad necesidad1 = mock(Necesidad.class);
        Necesidad necesidad2 = mock(Necesidad.class);

        when(necesidad1.esDeSubcategoria(subCategoria)).thenReturn(true);
        when(necesidad1.admiteNuevasAsignaciones()).thenReturn(true);
        when(necesidad2.esDeSubcategoria(subCategoria)).thenReturn(true);
        when(necesidad2.admiteNuevasAsignaciones()).thenReturn(true);

        EntidadBeneficiaria entidad1 = mock(EntidadBeneficiaria.class);
        EntidadBeneficiaria entidad2 = mock(EntidadBeneficiaria.class);

        when(entidad1.getNecesidades()).thenReturn(List.of(necesidad1));
        when(entidad2.getNecesidades()).thenReturn(List.of(necesidad2));

        Ranking ranking1 =
                new Ranking(
                        "alg1",
                        List.of(
                                new ElementoRanking(
                                        new CandidatoMatchmaking(necesidad1, entidad1), 1, 1.0)));

        Ranking ranking2 =
                new Ranking(
                        "alg2",
                        List.of(
                                new ElementoRanking(
                                        new CandidatoMatchmaking(necesidad2, entidad2), 1, 1.0)));

        AlgoritmoCompatibilidadSemantica algoritmo1 = mock(AlgoritmoCompatibilidadSemantica.class);

        AlgoritmoPrioridadSubatendidos algoritmo2 = mock(AlgoritmoPrioridadSubatendidos.class);

        when(algoritmo1.rankear(any(), any())).thenReturn(ranking1);
        when(algoritmo2.rankear(any(), any())).thenReturn(ranking2);

        VinculadorDonacionesNecesidades vinculador =
                new VinculadorDonacionesNecesidades(List.of(algoritmo1, algoritmo2));

        PropuestaMatchmaking propuesta =
                vinculador.aplicarAlgoritmos(donacion, List.of(entidad1, entidad2));

        assertTrue(propuesta.getCoincidencias().isEmpty());
    }

    @Test
    void noIncluyeNecesidadesSinDemandaDisponible() {
        DonacionSegmentada donacion = mock(DonacionSegmentada.class);
        Necesidad necesidad = mock(Necesidad.class);
        EntidadBeneficiaria entidad = mock(EntidadBeneficiaria.class);
        when(entidad.getNecesidades()).thenReturn(List.of(necesidad));
        AlgoritmoAsignacion algoritmo = mock(AlgoritmoAsignacion.class);
        when(algoritmo.rankear(donacion, List.of())).thenReturn(new Ranking("Prueba", List.of()));
        var propuesta =
                new VinculadorDonacionesNecesidades(List.of(algoritmo))
                        .aplicarAlgoritmos(donacion, List.of(entidad));
        verify(algoritmo).rankear(donacion, List.of());
        assertTrue(propuesta.getCoincidencias().isEmpty());
    }
}
