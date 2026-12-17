package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonanteJuridico;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository.ResumenBienesGestion;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService.DatosBienesGestion;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService.Filtro;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ConsultaDonacionesDepositoServiceTest {
    @Test
    void argumentosTipadosInvalidosNoAccedenAlRepositorio() {
        var repositorio = mock(DonacionSegmentadaRepository.class);
        var consulta = new ConsultaDonacionesDepositoService(repositorio);
        for (long entidad : new long[] {0L, -1L}) {
            assertThatThrownBy(
                            () ->
                                    consulta.consultar(
                                            new Filtro(null, entidad, null, null, null), 20, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("entidad");
        }
        assertThatThrownBy(
                        () ->
                                consulta.consultar(
                                        new Filtro(
                                                null,
                                                null,
                                                LocalDate.of(2026, 11, 21),
                                                LocalDate.of(2026, 11, 20),
                                                null),
                                        20,
                                        null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("registradaDesde");
        for (int limite : new int[] {0, 51}) {
            assertThatThrownBy(() -> consulta.consultar(null, limite, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("límite");
        }
        for (long cursor : new long[] {0L, -1L}) {
            assertThatThrownBy(() -> consulta.consultar(null, 20, cursor))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("cursor");
        }
        verifyNoInteractions(repositorio);
    }

    @Test
    void lotesVaciosNoConsultanYReferenciasFaltantesConservanNull() {
        var repositorio = mock(DonacionSegmentadaRepository.class);
        var consulta = new ConsultaDonacionesDepositoService(repositorio);
        assertThat(consulta.consultarDatosBienes(List.of())).isEmpty();
        assertThat(consulta.consultarNombresDonantes(List.of())).isEmpty();
        verifyNoInteractions(repositorio);
        when(repositorio.resumirBienesParaGestion(Set.of(7L))).thenReturn(List.of());
        when(repositorio.buscarConDonanteParaGestionPorIds(Set.of(7L))).thenReturn(List.of());
        assertThat(consulta.consultarDatosBienes(List.of(7L, 7L)))
                .containsEntry(7L, new DatosBienesGestion(null, null))
                .hasSize(1);
        assertThat(consulta.consultarNombresDonantes(List.of(7L, 7L)))
                .containsEntry(7L, null)
                .hasSize(1);
        verify(repositorio).resumirBienesParaGestion(Set.of(7L));
        verify(repositorio).buscarConDonanteParaGestionPorIds(Set.of(7L));
    }

    @Test
    void totalesIncompletosONoFinitosSonNullSinPerderVencimiento() {
        var repositorio = mock(DonacionSegmentadaRepository.class);
        var consulta = new ConsultaDonacionesDepositoService(repositorio);
        LocalDate vencimiento = LocalDate.of(2026, 12, 15);
        for (Double total :
                new Double[] {
                    null, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 4.5
                }) {
            for (long cantidades : new long[] {1L, 2L}) {
                var fila = mock(ResumenBienesGestion.class);
                when(fila.getId()).thenReturn(7L);
                when(fila.getTotal()).thenReturn(total);
                when(fila.getBienes()).thenReturn(2L);
                when(fila.getCantidades()).thenReturn(cantidades);
                when(fila.getFechaVencimiento()).thenReturn(vencimiento);
                when(repositorio.resumirBienesParaGestion(Set.of(7L))).thenReturn(List.of(fila));
                Double esperado =
                        total != null && Double.isFinite(total) && cantidades == 2L ? total : null;
                assertThat(consulta.consultarDatosBienes(List.of(7L)).get(7L))
                        .isEqualTo(new DatosBienesGestion(esperado, vencimiento));
            }
        }
    }

    @Test
    void nombresSeAsocianPorIdAunqueElRepositorioDevuelvaOtroOrden() {
        var repositorio = mock(DonacionSegmentadaRepository.class);
        var consulta = new ConsultaDonacionesDepositoService(repositorio);
        var primero = new DonacionSegmentada();
        primero.setId(1L);
        var donante = new DonanteJuridico();
        donante.setRazonSocial("Comunidad");
        primero.setDonante(donante);
        var segundo = new DonacionSegmentada();
        segundo.setId(2L);
        segundo.setDonante(donante);
        when(repositorio.buscarConDonanteParaGestionPorIds(Set.of(1L, 2L)))
                .thenReturn(List.of(segundo, primero));
        assertThat(consulta.consultarNombresDonantes(List.of(1L, 2L, 1L)))
                .containsEntry(1L, "Comunidad")
                .containsEntry(2L, "Comunidad")
                .hasSize(2);
    }
}
