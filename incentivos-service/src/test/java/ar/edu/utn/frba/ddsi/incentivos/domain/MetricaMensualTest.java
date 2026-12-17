package ar.edu.utn.frba.ddsi.incentivos.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Donacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.MetricaMensual;
import java.time.YearMonth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MetricaMensualTest {

    private MetricaMensual metrica;

    @BeforeEach
    void setUp() {
        metrica = new MetricaMensual(YearMonth.of(2023, 10));
    }

    @Test
    void cantidadDonacionesExitosas_cuentaSoloLasDonacionesMarcadasComoExitosas() {
        Donacion exitosa1 = mock(Donacion.class);
        when(exitosa1.isExitosa()).thenReturn(true);
        Donacion exitosa2 = mock(Donacion.class);
        when(exitosa2.isExitosa()).thenReturn(true);
        Donacion fallida = mock(Donacion.class);
        when(fallida.isExitosa()).thenReturn(false);

        metrica.agregarDonacion(exitosa1);
        metrica.agregarDonacion(fallida);
        metrica.agregarDonacion(exitosa2);

        assertEquals(2, metrica.cantidadDonacionesExitosas());
    }

    @Test
    void totalBienes_sumaElTotalDeBienesDeTodasLasDonaciones() {
        Donacion d1 = mock(Donacion.class);
        when(d1.totalBienes()).thenReturn(15.5);
        Donacion d2 = mock(Donacion.class);
        when(d2.totalBienes()).thenReturn(4.5);

        metrica.agregarDonacion(d1);
        metrica.agregarDonacion(d2);

        assertEquals(20.0, metrica.totalBienes());
    }
}
