package ar.edu.utn.frba.ddsi.incentivos.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Donacion.DonacionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Mision.ProgresoMisionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Perfil.PerfilMapper;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.ConfirmarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.*;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.DonacionesExitosas;
import ar.edu.utn.frba.ddsi.incentivos.repositories.PerfilRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.ports.NotificacionesPort;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PerfilConfirmacionTest {

    private final LocalDate fecha = LocalDate.of(2026, 10, 9);
    private Perfil perfil;
    private PerfilService service;
    private NotificacionesPort notificaciones;
    private DifusorDeHitosService difusor;

    @BeforeEach
    void setUp() {
        Mision primera =
                new Mision(
                        "Primera",
                        "Dos entregas",
                        2,
                        new Insignia("primera.svg", "Primer logro"),
                        new DonacionesExitosas(2));
        Mision siguiente =
                new Mision(
                        "Siguiente",
                        "Otras dos entregas",
                        2,
                        new Insignia("siguiente.svg", "Segundo logro"),
                        new DonacionesExitosas(2));
        perfil =
                new Perfil(
                        1L,
                        new Categoria("Bronce", null, new ArrayList<>(List.of(primera, siguiente))),
                        "Ana");
        for (long id = 10; id <= 12; id++) {
            perfil.registrar(
                    new Donacion(
                            id,
                            fecha,
                            List.of(new Bien(null, "Arroz", 1, "Alimentos", "Arroz", null)),
                            1L));
        }

        PerfilRepository repository = mock(PerfilRepository.class);
        notificaciones = mock(NotificacionesPort.class);
        difusor = mock(DifusorDeHitosService.class);
        service =
                new PerfilService(
                        repository,
                        mock(CategoriaService.class),
                        mock(ProgresoMisionMapper.class),
                        mock(PerfilMapper.class),
                        mock(DonacionMapper.class),
                        notificaciones,
                        difusor);
        when(repository.findByDonanteId(1L)).thenReturn(Optional.of(perfil));
    }

    @Test
    void repetirConfirmacionNoCompletaMisionNiDuplicaMetricas() {
        confirmar(10L, 20L, fecha);
        confirmar(10L, 99L, fecha.plusDays(1));

        assertEquals(1, perfil.getTotalDonacionesExitosas());
        assertEquals(1, perfil.getCantidadOrganizacionesAyudadas());
        assertEquals(20L, perfil.getOrganizacionesAyudadas().getFirst().getEntidadId());
        assertEquals(1, perfil.getMisionEnDesarrollo().getCantidadActual());
        assertEquals(List.of(10L), perfil.getMisionEnDesarrollo().getDonacionesContribuyentes());
        assertTrue(perfil.getMisionesCompletadas().isEmpty());
        assertEquals(1, perfil.getMetricasMensuales().getFirst().cantidadDonacionesExitosas());
        verifyNoInteractions(notificaciones, difusor);
    }

    @Test
    void repeticionTrasCompletarNoAvanzaLaSiguientePeroUnaNuevaEntregaSi() {
        confirmar(10L, 20L, fecha);
        confirmar(11L, 20L, fecha);
        ProgresoMision completada = perfil.getMisionesCompletadas().getFirst();
        ProgresoMision siguiente = perfil.getMisionEnDesarrollo();

        confirmar(10L, 20L, fecha.plusDays(1));
        confirmar(11L, 20L, fecha.plusDays(1));

        assertEquals(2, perfil.getTotalDonacionesExitosas());
        assertEquals(1, perfil.getMisionesCompletadas().size());
        assertEquals(fecha, completada.getFechaCompletada());
        assertEquals(0, siguiente.getCantidadActual());
        assertTrue(siguiente.estaPendiente());
        assertTrue(siguiente.getDonacionesContribuyentes().isEmpty());
        verify(notificaciones, times(1))
                .enviarNotificacion(
                        eq(perfil),
                        argThat(
                                aviso ->
                                        aviso.tipo()
                                                        == ar.edu.utn.frba.ddsi.incentivos.models
                                                                .entities.enums.TipoNotificacion
                                                                .MISION_CUMPLIDA
                                                && aviso.titulo() != null
                                                && aviso.fechaEmision() != null
                                                && aviso.mensaje().contains("Primera")));
        verify(difusor, times(1)).notificarHitoAlcanzado(any(HitoAlcanzado.class));

        confirmar(12L, 20L, fecha.plusDays(1));

        assertEquals(3, perfil.getTotalDonacionesExitosas());
        assertEquals(1, siguiente.getCantidadActual());
        assertEquals(List.of(12L), siguiente.getDonacionesContribuyentes());
        verifyNoMoreInteractions(notificaciones, difusor);
    }

    @Test
    void donacionNoRegistradaEnElPerfilNoGeneraProgresoNiMetricas() {
        confirmar(999L, 20L, fecha);

        assertEquals(0, perfil.getTotalDonacionesExitosas());
        assertEquals(0, perfil.getCantidadOrganizacionesAyudadas());
        assertEquals(0, perfil.getMisionEnDesarrollo().getCantidadActual());
        assertTrue(perfil.getMisionEnDesarrollo().estaPendiente());
        assertTrue(perfil.getMisionEnDesarrollo().getDonacionesContribuyentes().isEmpty());
        assertEquals(0, perfil.getMetricasMensuales().getFirst().cantidadDonacionesExitosas());
        verifyNoInteractions(notificaciones, difusor);
    }

    private void confirmar(Long donacionId, Long entidadId, LocalDate fechaConfirmacion) {
        service.confirmar(
                1L, new ConfirmarDonacionRequestDTO(donacionId, fechaConfirmacion, entidadId));
    }
}
