package ar.edu.utn.frba.ddsi.incentivos.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.ContextoProgreso;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.EventoIncentivo;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.Completitud;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.DonacionesExitosas;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.HabilDonador;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.Racha;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoEvento;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CriteriosTest {

    @Nested
    class CompletitudTest {
        @Test
        void calcularNuevoProgreso_devuelveLaCantidadDeCategoriasContadas() {
            Completitud criterio = new Completitud(3);
            ContextoProgreso contexto = mock(ContextoProgreso.class);
            when(contexto.getCategoriasContadas()).thenReturn(List.of("Ropa", "Alimentos"));
            EventoIncentivo evento = mock(EventoIncentivo.class);

            int progreso = criterio.calcularNuevoProgreso(contexto, evento);

            assertEquals(2, progreso);
        }
    }

    @Nested
    class DonacionesExitosasTest {
        @Test
        void aplicaA_soloAplicaAEventosDeDonacionExitosa() {
            DonacionesExitosas criterio = new DonacionesExitosas(5);
            EventoIncentivo eventoExitoso = mock(EventoIncentivo.class);
            when(eventoExitoso.getTipoEvento()).thenReturn(TipoEvento.DONACION_EXITOSA);

            EventoIncentivo eventoRegistrado = mock(EventoIncentivo.class);
            when(eventoRegistrado.getTipoEvento()).thenReturn(TipoEvento.DONACION_REGISTRADA);

            assertTrue(criterio.aplicaA(eventoExitoso));
            assertFalse(criterio.aplicaA(eventoRegistrado));
        }

        @Test
        void calcularNuevoProgreso_sumaUnoALaCantidadActualDelContexto() {
            DonacionesExitosas criterio = new DonacionesExitosas(5);
            ContextoProgreso contexto = mock(ContextoProgreso.class);
            when(contexto.getCantidadActual()).thenReturn(2);

            int nuevoProgreso = criterio.calcularNuevoProgreso(contexto, null);

            assertEquals(3, nuevoProgreso);
        }
    }

    @Nested
    class HabilDonadorTest {
        @Test
        void progresa_devuelveTrueSiElEventoTieneLaCantidadDeBienesRequeridaOMas() {
            HabilDonador criterio = new HabilDonador(10);
            ContextoProgreso contexto = mock(ContextoProgreso.class);
            EventoIncentivo evento = mock(EventoIncentivo.class);

            when(evento.getCantidadBienes()).thenReturn(15);
            assertTrue(criterio.progresa(contexto, evento));

            when(evento.getCantidadBienes()).thenReturn(5);
            assertFalse(criterio.progresa(contexto, evento));
        }
    }

    @Nested
    class RachaTest {
        @Test
        void debeResetear_devuelveTrueSiPasoMasDeUnMesDesdeLaUltimaActualizacion() {
            Racha criterio = new Racha();
            ContextoProgreso contexto = mock(ContextoProgreso.class);
            EventoIncentivo evento = mock(EventoIncentivo.class);

            // Última vez donó en Enero
            when(contexto.getFechaUltimaActualizacion()).thenReturn(LocalDate.of(2023, 1, 15));
            // Evento nuevo es en Marzo (pasaron 2 meses)
            when(evento.getFecha()).thenReturn(LocalDate.of(2023, 3, 10));

            assertTrue(criterio.debeResetear(contexto, evento));
        }
    }
}
