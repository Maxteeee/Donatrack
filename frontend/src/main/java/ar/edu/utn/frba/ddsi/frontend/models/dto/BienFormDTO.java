package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

public class BienFormDTO {

    @NotBlank(message = "El nombre del bien es obligatorio")
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria")
    private String descripcion;

    @NotNull(message = "La cantidad es obligatoria")
    @Positive(message = "La cantidad debe ser mayor a 0")
    private Double cantidad;

    @NotNull(message = "Seleccioná una subcategoría")
    private Long subCategoriaId;

    // Solo a CON_ESTADO
    private Boolean usado;

    // Solo a PERECEDERO
    @DateTimeFormat(pattern = "dd/MM/yyyy", fallbackPatterns = "d/M/uuuu")
    private LocalDate fechaVencimiento;

    @Size(max = 255, message = "La URL de la foto no puede superar los 255 caracteres")
    private String foto;

    private MultipartFile archivoFoto;

    public MultipartFile getArchivoFoto() {
        return archivoFoto;
    }

    public void setArchivoFoto(MultipartFile archivoFoto) {
        this.archivoFoto = archivoFoto;
    }

    @NotNull(message = "El peso es obligatorio")
    @Positive(message = "El peso debe ser mayor a 0")
    private Double pesoKg;

    @NotNull(message = "El volumen es obligatorio")
    @Positive(message = "El volumen debe ser mayor a 0")
    private Double volumenM3;

    // Constructor vacío exigido por Thymeleaf
    public BienFormDTO() {}

    // Getters y Setters
    // Lombock a futuro

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Double getCantidad() {
        return cantidad;
    }

    public void setCantidad(Double cantidad) {
        this.cantidad = cantidad;
    }

    public Long getSubCategoriaId() {
        return subCategoriaId;
    }

    public void setSubCategoriaId(Long subCategoriaId) {
        this.subCategoriaId = subCategoriaId;
    }

    public Boolean getUsado() {
        return usado;
    }

    public void setUsado(Boolean usado) {
        this.usado = usado;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }

    public Double getPesoKg() {
        return pesoKg;
    }

    public void setPesoKg(Double pesoKg) {
        this.pesoKg = pesoKg;
    }

    public Double getVolumenM3() {
        return volumenM3;
    }

    public void setVolumenM3(Double volumenM3) {
        this.volumenM3 = volumenM3;
    }
}
