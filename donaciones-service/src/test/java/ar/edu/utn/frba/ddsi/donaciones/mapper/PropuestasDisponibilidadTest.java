package ar.edu.utn.frba.ddsi.donaciones.mapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria.EntidadBeneficiariaMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Propuestas.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.*;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PropuestasDisponibilidadTest {
    @Test
    void propuestaGuardadaOcultaNecesidadComprometidaYLaRecuperaAlVencerElSegmento() {
        var entidadMapper = mock(EntidadBeneficiariaMapper.class);
        var mapper = new PropuestasMapper(entidadMapper, new RankingsMapper(entidadMapper));
        var sub =
                new SubCategoria(
                        "Sillas", new Categoria("Muebles"), TipoBien.SIMPLE, UnidadMedida.UNIDADES);
        var necesidad =
                new Necesidad(
                        TipoNecesidad.EXTRAORDINARIA, null, "Sillas", sub, 5, LocalDate.now());
        necesidad.setId(1L);
        var entidad = new EntidadBeneficiaria();
        entidad.setId(2L);
        var candidato = new CandidatoMatchmaking(necesidad, entidad);
        var donacion = mock(DonacionSegmentada.class);
        var propuesta =
                new PropuestaMatchmaking(
                        donacion,
                        List.of(new Coincidencia(null, candidato, 1)),
                        List.of(
                                new Ranking(
                                        "Prueba", List.of(new ElementoRanking(candidato, 1, 1)))));
        assertEquals(1, mapper.toDTO(propuesta).coincidenciasIds().size());
        assertEquals(1, mapper.toDTO(propuesta).rankings().getFirst().entradas().size());

        var asignada = mock(DonacionSegmentada.class);
        when(asignada.getCantidadTotal()).thenReturn(8.0);
        when(asignada.getEstadoActual()).thenReturn(new Asignada());
        necesidad.nuevaDonacion(asignada);
        assertTrue(mapper.toDTO(propuesta).coincidenciasIds().isEmpty());
        assertTrue(mapper.toDTO(propuesta).rankings().getFirst().entradas().isEmpty());
        assertEquals(1, propuesta.getCoincidencias().size());
        assertEquals(1, propuesta.getRankings().getFirst().getEntradas().size());

        when(asignada.getEstadoActual()).thenReturn(new Vencida());
        assertEquals(1, mapper.toDTO(propuesta).coincidenciasIds().size());
        assertEquals(1, mapper.toDTO(propuesta).rankings().getFirst().entradas().size());
    }
}
