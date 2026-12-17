package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class CamionFormDTO {
    @NotBlank(message = "La patente es obligatoria")
    private String patente;

    @NotNull(message = "El volumen es obligatorio")
    @Positive(message = "El volumen debe ser mayor a 0")
    private Double volumen;

    @NotNull(message = "La altura es obligatoria")
    @Positive(message = "La altura debe ser mayor a 0")
    private Double altura;

    @NotNull(message = "La capacidad de carga es obligatoria")
    @Positive(message = "La capacidad de carga debe ser mayor a 0")
    private Double capacidadCarga;

    private String choferId;

    public CamionFormDTO() {}

    public CamionFormDTO(
            String patente, Double volumen, Double altura, Double capacidadCarga, String choferId) {
        this.patente = patente;
        this.volumen = volumen;
        this.altura = altura;
        this.capacidadCarga = capacidadCarga;
        this.choferId = choferId;
    }

    public String getPatente() {
        return patente;
    }

    public void setPatente(String patente) {
        this.patente = patente;
    }

    public Double getVolumen() {
        return volumen;
    }

    public void setVolumen(Double volumen) {
        this.volumen = volumen;
    }

    public Double getAltura() {
        return altura;
    }

    public void setAltura(Double altura) {
        this.altura = altura;
    }

    public Double getCapacidadCarga() {
        return capacidadCarga;
    }

    public void setCapacidadCarga(Double capacidadCarga) {
        this.capacidadCarga = capacidadCarga;
    }

    public String getChoferId() {
        return choferId;
    }

    public void setChoferId(String choferId) {
        this.choferId = choferId;
    }
}
