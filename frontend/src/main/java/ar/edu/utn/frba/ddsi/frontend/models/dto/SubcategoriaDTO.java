package ar.edu.utn.frba.ddsi.frontend.models.dto;

// SIMPLE | PERECEDERO | CON_ESTADO.
public record SubcategoriaDTO(
        Long id,
        String nombre,
        Long categoriaId,
        String categoriaNombre,
        String tipo,
        String unidad) {}
