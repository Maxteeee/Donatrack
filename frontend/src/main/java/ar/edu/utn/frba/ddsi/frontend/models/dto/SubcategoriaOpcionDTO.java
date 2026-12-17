package ar.edu.utn.frba.ddsi.frontend.models.dto;

/** Opción del selector de subcategorías al registrar una necesidad. */
public record SubcategoriaOpcionDTO(Long id, String nombre, String categoria, String unidad) {
    public String etiqueta() {
        return nombre + " (" + unidad + ")";
    }
}
