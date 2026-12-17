package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Formulario de alta y de edición de una subcategoría. El mismo objeto sirve para las dos
 * operaciones: en la edición el servicio conserva la categoría de la subcategoría, así que no viaja
 * el {@code categoriaId}.
 */
public class SubcategoriaFormDTO {

    @NotBlank(message = "El nombre de la subcategoría es obligatorio")
    private String nombre;

    @NotNull(message = "Elegí la categoría a la que pertenece")
    private Long categoriaId;

    @NotNull(message = "Elegí el tipo de bien")
    private String tipo;

    @NotNull(message = "Elegí la unidad de medida")
    private String unidad;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getUnidad() {
        return unidad;
    }

    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }
}
