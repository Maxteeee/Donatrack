package ar.edu.utn.frba.ddsi.incentivos.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Perfil.IncentivosResumenMapper;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.PerfilNotFoundException;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.*;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.DonacionesExitosas;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.EstadoMision;
import ar.edu.utn.frba.ddsi.incentivos.repositories.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class IncentivosResumenServiceTest {

    private final LocalDate fecha = LocalDate.of(2026, 10, 10);
    private final PerfilRepository perfiles = mock(PerfilRepository.class);
    private final MisionRepository misiones = mock(MisionRepository.class);
    private final InsigniaRepository insignias = mock(InsigniaRepository.class);
    private final CategoriaRepository categorias = mock(CategoriaRepository.class);
    private final IncentivosResumenService service =
            new IncentivosResumenService(
                    perfiles, misiones, insignias, categorias, new IncentivosResumenMapper());
    private Perfil perfil;
    private Categoria primera;
    private List<Mision> catalogo;
    private List<Insignia> catalogoInsignias;

    @BeforeEach
    void preparar() {
        Mision inicio = mision(100L, "Primera entrega", 1);
        Mision actual = mision(200L, "Cinco entregas", 5);
        Mision futura = mision(300L, "Siguiente nivel", 3);
        Mision ultima = mision(400L, "Último nivel", 4);
        Categoria tercera = new Categoria("Oro", null, new ArrayList<>(List.of(ultima)));
        tercera.setId(2L);
        Categoria segunda = new Categoria("Plata", tercera, new ArrayList<>(List.of(futura)));
        segunda.setId(3L);
        primera = new Categoria("Bronce", segunda, new ArrayList<>(List.of(actual, inicio)));
        primera.setId(1L);
        perfil = new Perfil(1L, primera, "Ana");
        perfil.setId(99L);
        entregar(perfil, 10L);
        entregar(perfil, 11L);
        catalogo = List.of(ultima, actual, futura, inicio);
        Insignia sinMision = new Insignia("extra.svg", "Sin misión");
        sinMision.setId(500L);
        catalogoInsignias =
                List.of(
                        sinMision,
                        futura.getInsignia(),
                        inicio.getInsignia(),
                        ultima.getInsignia(),
                        actual.getInsignia());
        when(perfiles.findByDonanteId(1L)).thenReturn(Optional.of(perfil));
        when(misiones.findAllByOrderByIdAsc()).thenReturn(catalogo);
        when(insignias.findAllByOrderByIdAsc()).thenReturn(catalogoInsignias);
        when(categorias.findFirstByOrderByIdAsc()).thenReturn(Optional.of(primera));
    }

    @Test
    void combinaCatalogoCompletoConProgresoRealSinModificarPerfil() {
        var resumen = service.obtenerResumen(1L);

        assertEquals(
                List.of(200L, 100L, 300L, 400L),
                resumen.misiones().stream().map(m -> m.misionId()).toList());
        var actual = resumen.misiones().getFirst();
        assertEquals(1, actual.cantidadActual());
        assertEquals(5, actual.cantidadObjetivo());
        assertEquals(EstadoMision.EN_CURSO, actual.estado());
        assertFalse(actual.futura());
        assertEquals("Cinco entregas", actual.nombre());
        assertEquals("Descripción Cinco entregas", actual.descripcion());
        assertEquals("Insignia Cinco entregas", actual.insigniaRecompensa());
        assertEquals(EstadoMision.COMPLETADA, resumen.misiones().get(1).estado());
        for (var futura : resumen.misiones().subList(2, 4)) {
            assertEquals(0, futura.cantidadActual());
            assertEquals(EstadoMision.PENDIENTE, futura.estado());
            assertTrue(futura.futura());
        }
        assertEquals(1, resumen.insigniasGanadas());
        assertEquals(5, resumen.insigniasTotales());
        assertEquals(
                List.of(100L, 200L, 300L, 400L, 500L),
                resumen.insignias().stream().map(i -> i.insigniaId()).toList());
        assertTrue(resumen.insignias().getFirst().ganada());
        assertEquals(fecha, resumen.insignias().getFirst().fechaGanada());
        assertFalse(resumen.insignias().getLast().ganada());
        assertNull(resumen.insignias().getLast().fechaGanada());
        assertEquals(2, perfil.getProgresosMisiones().size());
        assertEquals(0, perfil.getMetricasMensuales().getFirst().getCantidadMisiones());
        verify(perfiles).findByDonanteId(1L);
        verifyNoMoreInteractions(perfiles);
        verify(misiones, never()).save(any());
        verify(insignias, never()).save(any());
        verify(categorias, never()).save(any());
    }

    @Test
    void mismaInsigniaEnMismaFechaPerteneceAlPerfilCorrespondiente() {
        Perfil otro = new Perfil(2L, primera, "Luis");
        when(perfiles.findByDonanteId(2L)).thenReturn(Optional.of(otro));
        assertEquals(0, service.obtenerResumen(2L).insigniasGanadas());
        assertEquals(1, service.obtenerResumen(1L).insigniasGanadas());

        entregar(otro, 20L);
        var resumenOtro = service.obtenerResumen(2L);
        assertEquals(1, resumenOtro.insigniasGanadas());
        assertEquals(fecha, resumenOtro.insignias().getFirst().fechaGanada());
        assertEquals(0, resumenOtro.misiones().getFirst().cantidadActual());
        assertEquals(1, service.obtenerResumen(1L).misiones().getFirst().cantidadActual());
    }

    @Test
    void catalogoVacioEsValidoSinCrearProgresosOMetricas() {
        perfil.setProgresosMisiones(new ArrayList<>());
        perfil.setMetricasMensuales(new ArrayList<>());
        when(misiones.findAllByOrderByIdAsc()).thenReturn(List.of());
        when(insignias.findAllByOrderByIdAsc()).thenReturn(List.of());

        var resumen = service.obtenerResumen(1L);

        assertTrue(resumen.misiones().isEmpty());
        assertTrue(resumen.insignias().isEmpty());
        assertEquals(0, resumen.insigniasGanadas());
        assertEquals(0, resumen.insigniasTotales());
        assertTrue(perfil.getProgresosMisiones().isEmpty());
        assertTrue(perfil.getMetricasMensuales().isEmpty());
    }

    @Test
    void perfilInexistenteNoSeConfundeConUnResumenVacio() {
        assertThrows(PerfilNotFoundException.class, () -> service.obtenerResumen(123L));
        verify(perfiles, never()).save(any());
        verify(misiones, never()).findAllByOrderByIdAsc();
        verify(insignias, never()).findAllByOrderByIdAsc();
    }

    @Test
    void noDuplicaInsigniasSiExistenProgresosCompletadosRepetidos() {
        perfil.getProgresosMisiones().add(perfil.getMisionesCompletadas().getFirst());
        var resumen = service.obtenerResumen(1L);
        assertEquals(1, resumen.insigniasGanadas());
        assertEquals(4, resumen.misiones().size());
    }

    private Mision mision(Long id, String nombre, int objetivo) {
        Insignia insignia = new Insignia(nombre + ".svg", "Insignia " + nombre);
        insignia.setId(id);
        Mision mision =
                new Mision(
                        nombre,
                        "Descripción " + nombre,
                        objetivo,
                        insignia,
                        new DonacionesExitosas(objetivo));
        mision.setId(id);
        return mision;
    }

    private void entregar(Perfil destino, Long id) {
        destino.registrar(new Donacion(id, fecha, List.of(), destino.getDonanteId()));
        destino.confirmar(id, 7L, fecha);
    }
}
