package ar.edu.utn.frba.ddsi.frontend.models.dto;

import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import ar.edu.utn.frba.ddsi.frontend.models.presentation.CatalogoEstados;
import java.util.List;

/**
 * Donación asignada a una entidad beneficiaria. Los datos de la entrega (id, estado, fotos) vienen
 * de Logística y pueden faltar si todavía no se planificó o si ese servicio no respondió.
 */
public record DonacionAsignadaDTO(
        Long id,
        String nombreBien,
        String descripcion,
        String categoria,
        EstadoDonacion estado,
        String donante,
        String cantidad,
        String fechaDonacion,
        String fechaAsignada,
        Long entregaId,
        String estadoEntrega,
        int donacionesEnEntrega,
        List<String> fotos) {
    public DonacionAsignadaDTO conEntrega(
            Long entregaId, String estadoEntrega, int donacionesEnEntrega, List<String> fotos) {
        return new DonacionAsignadaDTO(
                id,
                nombreBien,
                descripcion,
                categoria,
                estado,
                donante,
                cantidad,
                fechaDonacion,
                fechaAsignada,
                entregaId,
                estadoEntrega,
                donacionesEnEntrega,
                fotos);
    }

    public String estadoEtiqueta() {
        return CatalogoEstados.resolver(CatalogoEstados.Entidad.DONACION, estado).etiqueta();
    }

    public String estadoClase() {
        return CatalogoEstados.resolver(CatalogoEstados.Entidad.DONACION, estado).variante();
    }

    /** La recepción se confirma sobre la entrega completa mientras el camión está en traslado. */
    public boolean puedeConfirmar() {
        return entregaId != null
                && estado == EstadoDonacion.EN_CAMINO
                && "EN_TRASLADO".equals(estadoEntrega);
    }

    public boolean puedeCargarFotos() {
        return entregaId != null && "ENTREGADA".equals(estadoEntrega);
    }
}
