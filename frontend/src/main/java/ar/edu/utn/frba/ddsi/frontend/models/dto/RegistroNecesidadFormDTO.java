package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.time.LocalDate;

public class RegistroNecesidadFormDTO {
    private Long id;
    private String nombre;
    private LocalDate fechaLimite;
    private String descripcion;
    private Long categoriaId;
    private Long subcategoriaId;
    private double cantidad;
    private String unidad;

    public RegistroNecesidadFormDTO() {}

    public RegistroNecesidadFormDTO(
            Long id,
            String nombre,
            LocalDate fechaLimite,
            String descripcion,
            Long categoriaId,
            Long subcategoriaId,
            double cantidad,
            String unidad) {
        this.id = id;
        this.nombre = nombre;
        this.fechaLimite = fechaLimite;
        this.descripcion = descripcion;
        this.categoriaId = categoriaId;
        this.subcategoriaId = subcategoriaId;
        this.cantidad = cantidad;
        this.unidad = unidad;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(LocalDate fechaLimite) {
        this.fechaLimite = fechaLimite;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
    }

    public Long getSubcategoriaId() {
        return subcategoriaId;
    }

    public void setSubcategoriaId(Long subcategoriaId) {
        this.subcategoriaId = subcategoriaId;
    }

    public double getCantidad() {
        return cantidad;
    }

    public void setCantidad(double cantidad) {
        this.cantidad = cantidad;
    }

    public String getUnidad() {
        return unidad;
    }

    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }
}
