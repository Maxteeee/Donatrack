package ar.edu.utn.frba.ddsi.incentivos.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Donacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PerfilTest {

    private Perfil perfil;
    private Categoria categoriaMock;

    @BeforeEach
    void setUp() {
        categoriaMock = mock(Categoria.class);
        Mision misionMock = mock(Mision.class);
        when(categoriaMock.obtenerSiguienteMision(null)).thenReturn(misionMock);

        perfil = new Perfil(1L, categoriaMock, "Juan");
    }

    @Test
    void registrar_incrementaTotalDonacionesYTotalBienes() {
        Donacion donacionMock = mock(Donacion.class);
        when(donacionMock.getFecha()).thenReturn(LocalDate.now());
        when(donacionMock.totalBienes()).thenReturn(50.0);

        perfil.registrar(donacionMock);

        assertEquals(1, perfil.getTotalDonaciones());
        assertEquals(50.0, perfil.getTotalBienesDonados());
        assertEquals(1, perfil.getMetricasMensuales().size());
    }
}
