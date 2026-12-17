package ar.edu.utn.frba.ddsi.incentivos.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.ProgresoMision;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CategoriaTest {

    private Categoria categoria;
    private Mision mision1;
    private Mision mision2;

    @BeforeEach
    void setUp() {
        mision1 = mock(Mision.class);
        mision2 = mock(Mision.class);
        categoria = new Categoria("Principiante", null, List.of(mision1, mision2));
    }

    @Test
    void estaCompleta_devuelveTrueCuandoTodasLasMisionesEstanCompletadas() {
        ProgresoMision pm1 = mock(ProgresoMision.class);
        ProgresoMision pm2 = mock(ProgresoMision.class);
        when(pm1.getMision()).thenReturn(mision1);
        when(pm2.getMision()).thenReturn(mision2);
        when(mision1.estaCompleta(anyInt())).thenReturn(true);
        when(mision2.estaCompleta(anyInt())).thenReturn(true);

        assertTrue(categoria.estaCompleta(List.of(pm1, pm2)));
    }

    @Test
    void obtenerSiguienteMision_devuelveLaMisionContiguaCorrecta() {
        assertEquals(mision2, categoria.obtenerSiguienteMision(mision1));
    }

    @Test
    void obtenerSiguienteMision_devuelveNullSiEsLaUltimaMision() {
        assertNull(categoria.obtenerSiguienteMision(mision2));
    }

    @Test
    void secuenciaPorIdNoDependeDelOrdenDeLaListaRecibida() {
        Mision primera = new Mision("Primera", "", 1, null, null);
        primera.setId(10L);
        Mision segunda = new Mision("Segunda", "", 1, null, null);
        segunda.setId(20L);
        Categoria desordenada = new Categoria("Prueba", null, List.of(segunda, primera));

        assertSame(primera, desordenada.obtenerSiguienteMision(null));
        assertSame(segunda, desordenada.obtenerSiguienteMision(primera));
        assertNull(desordenada.obtenerSiguienteMision(segunda));
    }
}
