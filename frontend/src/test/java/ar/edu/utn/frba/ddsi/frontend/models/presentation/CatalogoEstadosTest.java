package ar.edu.utn.frba.ddsi.frontend.models.presentation;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.frontend.models.dto.MisionProgresoDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoMision;
import ar.edu.utn.frba.ddsi.frontend.models.presentation.CatalogoEstados.Entidad;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CatalogoEstadosTest {
    private final CatalogoEstados catalogo = new CatalogoEstados();

    @ParameterizedTest
    @CsvSource({
        "DONACION,PENDIENTE,Pendiente,pendiente",
        "DONACION,Deposito,En depósito,pendiente",
        "DONACION,Asignada,Asignada,progreso",
        "DONACION,ListaParaEntregar,Lista para entregar,progreso",
        "DONACION,EnTraslado,En traslado,progreso",
        "DONACION,EN_CAMINO,En traslado,progreso",
        "DONACION,Entregada,Entregada,exito",
        "DONACION,EntregaFallida,Entrega fallida,fallo",
        "DONACION,Vencida,Vencida,fallo",
        "DONACION,CANCELADA,Cancelada,neutral",
        "ENTREGA,PENDIENTE,Pendiente,pendiente",
        "ENTREGA,PLANIFICADA,Planificada,progreso",
        "ENTREGA,EN_TRASLADO,En traslado,progreso",
        "ENTREGA,ENTREGADA,Entregada,exito",
        "ENTREGA,NO_RECIBIDA,No recibida,fallo",
        "CAMION,DISPONIBLE,Disponible,exito",
        "CAMION,EN_RUTA,En ruta,progreso",
        "MISION,PENDIENTE,Pendiente,pendiente",
        "MISION,EN_CURSO,En curso,progreso",
        "MISION,COMPLETADA,Completada,exito",
        "MISION,FUTURA,Próximamente,neutral",
        "NECESIDAD,PENDIENTE,Pendiente,pendiente",
        "NECESIDAD,EN_PROCESO,En proceso,progreso",
        "NECESIDAD,COMPLETADA,Satisfecha,exito",
        "NECESIDAD,PENDIENTE_RECEPCION,Pendiente de recepción,progreso",
        "INSIGNIA,GANADA,Ganada,exito",
        "INSIGNIA,NO_GANADA,No ganada,neutral"
    })
    void cadaEntidadTieneEtiquetaYVariante(
            Entidad entidad, String estado, String etiqueta, String variante) {
        assertEquals(
                new CatalogoEstados.EstadoVisual(etiqueta, variante),
                CatalogoEstados.resolver(entidad, estado));
    }

    @ParameterizedTest
    @EnumSource(EstadoDonacion.class)
    void enumsYStringsCompartenPresentacion(EstadoDonacion estado) {
        assertEquals(catalogo.donacion(estado.name()), catalogo.donacion(estado));
        assertEquals(catalogo.donacion(estado).etiqueta(), estado.getEtiqueta());
        assertNotEquals("Sin información", estado.getEtiqueta());
    }

    @ParameterizedTest
    @CsvSource({
        "Deposito,DEPOSITO",
        "Asignada,ASIGNADA",
        "ListaParaEntregar,LISTA_PARA_ENTREGAR",
        "EnTraslado,EN_CAMINO",
        "Entregada,ENTREGADA",
        "EntregaFallida,ENTREGA_FALLIDA",
        "Vencida,VENCIDA"
    })
    void estadosDelBackendYDelPortalSonEquivalentes(String backend, EstadoDonacion frontend) {
        assertEquals(catalogo.donacion(backend), catalogo.donacion(frontend));
        assertEquals(frontend, EstadoDonacion.desdeBackend(backend));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"NUEVO_ESTADO", "<script>"})
    void valoresAusentesODesconocidosSonNeutrales(String estado) {
        for (Entidad entidad : Entidad.values()) {
            assertEquals(
                    new CatalogoEstados.EstadoVisual("Sin información", "neutral"),
                    CatalogoEstados.resolver(entidad, estado));
        }
        assertEquals(
                new CatalogoEstados.EventoVisual("bi-bell-fill", "neutral"),
                catalogo.evento(estado));
    }

    @ParameterizedTest
    @CsvSource({
        "ASIGNADA,bi-check-circle-fill,progreso",
        "EN_CAMINO,bi-truck,progreso",
        "EN_TRASLADO,bi-truck,progreso",
        "RECEPCION_CONFIRMADA,bi-box-seam-fill,exito",
        "MISION_CUMPLIDA,bi-award-fill,exito",
        "ENTREGA_FALLIDA,bi-exclamation-triangle-fill,fallo",
        "CAMBIO_CATEGORIA,bi-arrow-up-circle-fill,progreso"
    })
    void eventosCompartenIconosYSemantica(String tipo, String icono, String variante) {
        assertEquals(new CatalogoEstados.EventoVisual(icono, variante), catalogo.evento(tipo));
    }

    @ParameterizedTest
    @EnumSource(EstadoMision.class)
    void misionesFuturasRespetanLaPrioridadDeCompletada(EstadoMision estado) {
        assertEquals(
                estado == EstadoMision.COMPLETADA ? "Completada" : "Próximamente",
                catalogo.mision(mision(estado, true)).etiqueta());
        assertEquals(
                CatalogoEstados.resolver(Entidad.MISION, estado),
                catalogo.mision(mision(estado, false)));
    }

    @ParameterizedTest
    @CsvSource({
        "false,0,0,Pendiente,10 kg",
        "false,0,5,En proceso,10 kg",
        "false,5,5,En proceso,5 kg",
        "false,0,10,Pendiente de recepción,10 kg",
        "false,5,12,Pendiente de recepción,5 kg",
        "true,10,10,Satisfecha,0 kg",
        "true,12,12,Satisfecha,0 kg"
    })
    void necesidadesDistinguenAsignacionYRecepcion(
            boolean satisfecha,
            double recibida,
            double asignada,
            String etiqueta,
            String faltante) {
        var necesidad =
                new NecesidadDTO(
                        1L,
                        "Alimentos",
                        "Arroz",
                        "kg",
                        "EXTRAORDINARIA",
                        "Arroz",
                        10,
                        recibida,
                        "19/10/2026",
                        satisfecha,
                        null,
                        asignada,
                        10,
                        null,
                        null);
        assertEquals(etiqueta, catalogo.necesidad(necesidad).etiqueta());
        assertEquals(etiqueta, necesidad.estado());
        assertEquals(faltante, necesidad.faltante());
    }

    @Test
    void booleanosYObjetosAusentesTienenPresentacionExplicita() {
        assertEquals("Disponible", catalogo.camion(false).etiqueta());
        assertEquals("En ruta", catalogo.camion(true).etiqueta());
        assertEquals("Ganada", catalogo.insignia(true).etiqueta());
        assertEquals("No ganada", catalogo.insignia(false).etiqueta());
        Stream.of(
                        catalogo.camion(null),
                        catalogo.insignia(null),
                        catalogo.necesidad(null),
                        catalogo.mision(null))
                .forEach(e -> assertEquals("Sin información", e.etiqueta()));
        assertThrows(
                IllegalArgumentException.class, () -> EstadoDonacion.desdeBackend("NUEVO_ESTADO"));
    }

    private MisionProgresoDTO mision(EstadoMision estado, boolean futura) {
        return new MisionProgresoDTO(
                1L, "Misión", "Descripción", "Insignia", 0, 10, estado, futura);
    }
}
