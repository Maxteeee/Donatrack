package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.constraints.NotBlank;

// Form de asignacion en Gestion de deposito Admin
public class AsignacionDepositoFormDTO {

    @NotBlank private String destino;

    public String getDestino() {
        return destino;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public Long entidadId() {
        return Long.valueOf(destino.split(":")[0]);
    }

    public Long necesidadId() {
        return Long.valueOf(destino.split(":")[1]);
    }
}
