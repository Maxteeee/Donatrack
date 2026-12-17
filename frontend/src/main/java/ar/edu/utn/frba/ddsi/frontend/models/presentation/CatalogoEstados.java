package ar.edu.utn.frba.ddsi.frontend.models.presentation;

import ar.edu.utn.frba.ddsi.frontend.models.dto.MisionProgresoDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoMision;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Presentación compartida; los identificadores y las reglas de negocio no se modifican. */
@Component("estados")
public class CatalogoEstados {
    public record EstadoVisual(String etiqueta, String variante) {}

    public record EventoVisual(String icono, String variante) {}

    public enum Entidad {
        DONACION,
        ENTREGA,
        CAMION,
        MISION,
        NECESIDAD,
        INSIGNIA
    }

    private static final EstadoVisual SIN_INFORMACION = visual("Sin información", "neutral");

    private static final Map<Entidad, Map<String, EstadoVisual>> ESTADOS =
            Map.of(
                    Entidad.DONACION,
                            Map.ofEntries(
                                    Map.entry("PENDIENTE", visual("Pendiente", "pendiente")),
                                    Map.entry("DEPOSITO", visual("En depósito", "pendiente")),
                                    Map.entry("ASIGNADA", visual("Asignada", "progreso")),
                                    Map.entry(
                                            "LISTAPARAENTREGAR",
                                            visual("Lista para entregar", "progreso")),
                                    Map.entry("ENCAMINO", visual("En traslado", "progreso")),
                                    Map.entry("ENTRASLADO", visual("En traslado", "progreso")),
                                    Map.entry("ENTREGADA", visual("Entregada", "exito")),
                                    Map.entry("ENTREGAFALLIDA", visual("Entrega fallida", "fallo")),
                                    Map.entry("VENCIDA", visual("Vencida", "fallo")),
                                    Map.entry("CANCELADA", visual("Cancelada", "neutral"))),
                    Entidad.ENTREGA,
                            Map.of(
                                    "PENDIENTE", visual("Pendiente", "pendiente"),
                                    "PLANIFICADA", visual("Planificada", "progreso"),
                                    "ENTRASLADO", visual("En traslado", "progreso"),
                                    "ENTREGADA", visual("Entregada", "exito"),
                                    "NORECIBIDA", visual("No recibida", "fallo")),
                    Entidad.CAMION,
                            Map.of(
                                    "DISPONIBLE", visual("Disponible", "exito"),
                                    "ENRUTA", visual("En ruta", "progreso")),
                    Entidad.MISION,
                            Map.of(
                                    "PENDIENTE", visual("Pendiente", "pendiente"),
                                    "ENCURSO", visual("En curso", "progreso"),
                                    "COMPLETADA", visual("Completada", "exito"),
                                    "FUTURA", visual("Próximamente", "neutral")),
                    Entidad.NECESIDAD,
                            Map.of(
                                    "PENDIENTE", visual("Pendiente", "pendiente"),
                                    "ENPROCESO", visual("En proceso", "progreso"),
                                    "PENDIENTERECEPCION",
                                            visual("Pendiente de recepción", "progreso"),
                                    "COMPLETADA", visual("Satisfecha", "exito")),
                    Entidad.INSIGNIA,
                            Map.of(
                                    "GANADA", visual("Ganada", "exito"),
                                    "NOGANADA", visual("No ganada", "neutral")));

    private static final Map<String, EventoVisual> EVENTOS =
            Map.of(
                    "ASIGNADA", new EventoVisual("bi-check-circle-fill", "progreso"),
                    "ENCAMINO", new EventoVisual("bi-truck", "progreso"),
                    "ENTRASLADO", new EventoVisual("bi-truck", "progreso"),
                    "RECEPCIONCONFIRMADA", new EventoVisual("bi-box-seam-fill", "exito"),
                    "MISIONCUMPLIDA", new EventoVisual("bi-award-fill", "exito"),
                    "ENTREGAFALLIDA", new EventoVisual("bi-exclamation-triangle-fill", "fallo"),
                    "CAMBIOCATEGORIA", new EventoVisual("bi-arrow-up-circle-fill", "progreso"));

    private static EstadoVisual visual(String etiqueta, String variante) {
        return new EstadoVisual(etiqueta, variante);
    }

    private static String clave(Object valor) {
        if (valor == null) return "";
        String identificador = valor instanceof Enum<?> e ? e.name() : valor.toString();
        return identificador.replace("_", "").toUpperCase(java.util.Locale.ROOT);
    }

    public static EstadoVisual resolver(Entidad entidad, Object estado) {
        return ESTADOS.getOrDefault(entidad, Map.of()).getOrDefault(clave(estado), SIN_INFORMACION);
    }

    public EstadoVisual donacion(Object estado) {
        return resolver(Entidad.DONACION, estado);
    }

    public EstadoVisual entrega(Object estado) {
        return resolver(Entidad.ENTREGA, estado);
    }

    public EstadoVisual camion(Boolean enRuta) {
        return resolver(Entidad.CAMION, enRuta == null ? null : enRuta ? "EN_RUTA" : "DISPONIBLE");
    }

    public EstadoVisual mision(MisionProgresoDTO mision) {
        if (mision == null) return SIN_INFORMACION;
        Object estado =
                mision.estado() == EstadoMision.COMPLETADA
                        ? EstadoMision.COMPLETADA
                        : mision.futura() ? "FUTURA" : mision.estado();
        return resolver(Entidad.MISION, estado);
    }

    public EstadoVisual necesidad(NecesidadDTO necesidad) {
        if (necesidad == null) return SIN_INFORMACION;
        return resolver(Entidad.NECESIDAD, necesidad.codigoEstado());
    }

    public EstadoVisual insignia(Boolean ganada) {
        return resolver(Entidad.INSIGNIA, ganada == null ? null : ganada ? "GANADA" : "NO_GANADA");
    }

    public EventoVisual evento(Object tipo) {
        return EVENTOS.getOrDefault(clave(tipo), new EventoVisual("bi-bell-fill", "neutral"));
    }
}
