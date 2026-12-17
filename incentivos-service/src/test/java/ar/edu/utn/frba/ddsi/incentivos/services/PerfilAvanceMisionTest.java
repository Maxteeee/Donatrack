package ar.edu.utn.frba.ddsi.incentivos.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Donacion.DonacionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Mision.ProgresoMisionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Perfil.PerfilMapper;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.RegistrarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.*;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.HabilDonador;
import ar.edu.utn.frba.ddsi.incentivos.repositories.PerfilRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.ports.NotificacionesPort;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PerfilAvanceMisionTest {

    @ParameterizedTest
    @ValueSource(strings = {"MISMA_CATEGORIA", "SIGUIENTE_CATEGORIA", "FINAL"})
    void completarAlRegistrarAvanzaSinCompletarDosVecesNiOmitirLaSiguiente(String escenario) {
        Mision primera =
                new Mision(
                        "Primera",
                        "Un bien",
                        1,
                        new Insignia("primera.svg", "Primer logro"),
                        new HabilDonador(1));
        Mision siguiente =
                new Mision(
                        "Siguiente",
                        "Dos bienes",
                        2,
                        new Insignia("siguiente.svg", "Segundo logro"),
                        new HabilDonador(2));
        Categoria categoriaSiguiente =
                new Categoria("Plata", null, new ArrayList<>(List.of(siguiente)));
        Categoria categoria =
                new Categoria(
                        "Bronce",
                        escenario.equals("SIGUIENTE_CATEGORIA") ? categoriaSiguiente : null,
                        new ArrayList<>(
                                escenario.equals("MISMA_CATEGORIA")
                                        ? List.of(primera, siguiente)
                                        : List.of(primera)));
        Perfil perfil = new Perfil(1L, categoria, "Ana");
        ProgresoMision progreso = spy(perfil.getMisionEnDesarrollo());
        perfil.getProgresosMisiones().set(0, progreso);

        PerfilRepository repository = mock(PerfilRepository.class);
        DonacionMapper donacionMapper = mock(DonacionMapper.class);
        NotificacionesPort notificaciones = mock(NotificacionesPort.class);
        PerfilService service =
                new PerfilService(
                        repository,
                        mock(CategoriaService.class),
                        mock(ProgresoMisionMapper.class),
                        mock(PerfilMapper.class),
                        donacionMapper,
                        notificaciones,
                        mock(DifusorDeHitosService.class));
        LocalDate fecha = LocalDate.now();
        var request = new RegistrarDonacionRequestDTO(10L, fecha, List.of(), 1L);
        Donacion donacion =
                new Donacion(
                        10L,
                        fecha,
                        List.of(new Bien(null, "Arroz", 1, "Alimentos", "Arroz", null)),
                        1L);
        when(repository.findByDonanteId(1L)).thenReturn(Optional.of(perfil));
        when(donacionMapper.toEntity(request)).thenReturn(donacion);

        service.registrar(1L, request);

        verify(progreso, times(1)).completar();
        assertTrue(progreso.estaCompleta());
        assertEquals(fecha, progreso.getFechaCompletada());
        assertEquals(1, perfil.getMisionesCompletadas().size());
        assertEquals(1, perfil.getMetricaPeriodoActual().getCantidadMisiones());
        if (escenario.equals("FINAL")) {
            assertNull(perfil.getMisionEnDesarrollo());
            assertEquals(1, perfil.getProgresosMisiones().size());
        } else {
            assertEquals(2, perfil.getProgresosMisiones().size());
            assertSame(siguiente, perfil.getMisionEnDesarrollo().getMision());
            assertTrue(perfil.getMisionEnDesarrollo().estaPendiente());
            assertEquals(0, perfil.getMisionEnDesarrollo().getCantidadActual());
            assertSame(
                    escenario.equals("SIGUIENTE_CATEGORIA") ? categoriaSiguiente : categoria,
                    perfil.getCategoria());
        }
        verify(repository).save(perfil);
        verify(notificaciones)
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
    }
}
