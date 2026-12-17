package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.ArrayList;
import java.util.List;

public class RegistroDonacionFormDTO {

    @NotNull(message = "El ID del donante es obligatorio")
    @Positive(message = "El ID del donante debe ser mayor a 0")
    private Long donanteId;

    // Texto visible del donante elegido en el formulario; solo para restaurar la
    // seleccion tras un re-render con errores, no se envia al microservicio.
    private String donanteTexto;

    @NotBlank(message = "La descripción de la donación es obligatoria")
    private String descripcion;

    @Valid
    @NotEmpty(message = "Cargá al menos un bien")
    private List<BienFormDTO> bienes;

    public RegistroDonacionFormDTO() {
        // Inicializamos la lista y agregamos un elemento vacío para que Thymeleaf pueda renderizar
        // la primera fila del formulario
        this.bienes = new ArrayList<>();
        this.bienes.add(new BienFormDTO());
    }

    // Getters y Setters --> Lombock a futuro
    public Long getDonanteId() {
        return donanteId;
    }

    public void setDonanteId(Long donanteId) {
        this.donanteId = donanteId;
    }

    public String getDonanteTexto() {
        return donanteTexto;
    }

    public void setDonanteTexto(String donanteTexto) {
        this.donanteTexto = donanteTexto;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public List<BienFormDTO> getBienes() {
        return bienes;
    }

    public void setBienes(List<BienFormDTO> bienes) {
        this.bienes = bienes;
    }
}
