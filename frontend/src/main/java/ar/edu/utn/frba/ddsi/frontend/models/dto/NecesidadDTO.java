package ar.edu.utn.frba.ddsi.frontend.models.dto;

import ar.edu.utn.frba.ddsi.frontend.models.presentation.CatalogoEstados;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Necesidad de una entidad beneficiaria, lista para mostrar en su portal. */
public record NecesidadDTO(
        Long id,
        String categoria,
        String subcategoria,
        String unidad,
        String tipo,
        String descripcion,
        double cantidadSolicitada,
        double cantidadRecibida,
        String fechaRegistrada,
        boolean satisfecha,
        String periodo,
        double cantidadAsignada,
        double cantidadObjetivoEtapa,
        LocalDate fechaInicioEtapa,
        LocalDate fechaFinEtapa) {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public boolean esRecurrente() {
        return "RECURRENTE".equals(tipo);
    }

    public boolean pendienteRecepcion() {
        return !satisfecha
                && cantidadAsignada >= cantidadObjetivoEtapa
                && cantidadObjetivoEtapa > 0;
    }

    public String codigoEstado() {
        if (satisfecha) return "COMPLETADA";
        if (pendienteRecepcion()) return "PENDIENTE_RECEPCION";
        return cantidadAsignada > 0 || cantidadRecibida > 0 ? "EN_PROCESO" : "PENDIENTE";
    }

    public String estado() {
        return CatalogoEstados.resolver(CatalogoEstados.Entidad.NECESIDAD, codigoEstado())
                .etiqueta();
    }

    public String inicioPeriodo() {
        return fechaInicioEtapa == null ? "" : FECHA.format(fechaInicioEtapa);
    }

    public String proximaRenovacion() {
        return fechaFinEtapa == null ? "" : FECHA.format(fechaFinEtapa);
    }

    public String objetivoSiguientePeriodo() {
        return Cantidades.formatear(cantidadSolicitada) + " " + unidad;
    }

    public String faltante() {
        return Cantidades.formatear(Math.max(0, cantidadObjetivoEtapa - cantidadRecibida))
                + " "
                + unidad;
    }

    public String progreso() {
        return Cantidades.formatear(cantidadRecibida)
                + " de "
                + Cantidades.formatear(cantidadObjetivoEtapa)
                + " "
                + unidad;
    }
}
