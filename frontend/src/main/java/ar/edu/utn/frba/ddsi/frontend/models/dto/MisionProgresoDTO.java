package ar.edu.utn.frba.ddsi.frontend.models.dto;

import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoMision;

public record MisionProgresoDTO(
        Long misionId,
        String nombre,
        String descripcion,
        String insigniaRecompensa,
        int cantidadActual,
        int cantidadObjetivo,
        EstadoMision estado,
        boolean futura) {
    public boolean estaCompleta() {
        return estado == EstadoMision.COMPLETADA;
    }
}
