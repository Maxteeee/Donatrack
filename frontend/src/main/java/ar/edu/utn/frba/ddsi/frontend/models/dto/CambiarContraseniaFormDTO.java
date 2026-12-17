package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CambiarContraseniaFormDTO {

    @NotBlank(message = "Ingresá tu contraseña actual")
    private String actual;

    @NotBlank(message = "Ingresá una nueva contraseña")
    @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
    private String nueva;

    @NotBlank(message = "Confirmá la contraseña")
    private String confirmacion;

    public String getActual() {
        return actual;
    }

    public void setActual(String actual) {
        this.actual = actual;
    }

    public String getNueva() {
        return nueva;
    }

    public void setNueva(String nueva) {
        this.nueva = nueva;
    }

    public String getConfirmacion() {
        return confirmacion;
    }

    public void setConfirmacion(String confirmacion) {
        this.confirmacion = confirmacion;
    }
}
