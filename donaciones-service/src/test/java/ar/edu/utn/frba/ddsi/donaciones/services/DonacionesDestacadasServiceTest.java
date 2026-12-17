package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.*;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DonacionesDestacadasServiceTest {
    private final DonacionSegmentadaRepository repository =
            mock(DonacionSegmentadaRepository.class);
    private final DonacionSegmentadaService service =
            new DonacionSegmentadaService(
                    repository, null, null, null, null, null, null, null, null, null);

    private DonacionSegmentada elegible() {
        var d = new DonacionSegmentada();
        d.setFecha(PeriodoDestacadas.hoy());
        d.setEstadoActual(new Entregada());
        d.setEntidadAsignada(new EntidadBeneficiaria());
        when(repository.buscarPorId(1L)).thenReturn(Optional.of(d));
        return d;
    }

    @Test
    void marcaDesmarcaYPeticionesRepetidasSonIdempotentes() {
        var d = elegible();
        assertFalse(d.isEsDestacada());
        service.actualizarDestacada(1L, true);
        service.actualizarDestacada(1L, true);
        assertTrue(d.isEsDestacada());
        d.setFecha(PeriodoDestacadas.hoy().minusDays(30));
        d.setEstadoActual(new Deposito());
        d.setEntidadAsignada(null);
        service.actualizarDestacada(1L, false);
        service.actualizarDestacada(1L, false);
        assertFalse(d.isEsDestacada());
        verify(repository, times(4)).guardar(d);
    }

    @Test
    void rechazaEstadoEntidadYFechasFueraDelPeriodo() {
        var d = elegible();
        d.setEstadoActual(new Deposito());
        assertThrows(BusinessRuleException.class, () -> service.actualizarDestacada(1L, true));
        d.setEstadoActual(new Entregada());
        d.setEntidadAsignada(null);
        assertThrows(BusinessRuleException.class, () -> service.actualizarDestacada(1L, true));
        d.setEntidadAsignada(new EntidadBeneficiaria());
        for (LocalDate fecha :
                java.util.List.of(
                        PeriodoDestacadas.hoy().minusDays(30),
                        PeriodoDestacadas.hoy().plusDays(1))) {
            d.setFecha(fecha);
            assertThrows(BusinessRuleException.class, () -> service.actualizarDestacada(1L, true));
        }
        d.setFecha(PeriodoDestacadas.hoy().minusDays(29));
        service.actualizarDestacada(1L, true);
        assertTrue(d.isEsDestacada());
    }

    @Test
    void donacionInexistente() {
        when(repository.buscarPorId(1L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.actualizarDestacada(1L, true));
    }
}
