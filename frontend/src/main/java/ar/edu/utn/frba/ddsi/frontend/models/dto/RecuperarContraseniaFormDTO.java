package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class RecuperarContraseniaFormDTO {

    @NotBlank(message = "Ingresá tu correo electrónico")
    @Email(message = "Ingresá un correo electrónico válido")
    private String email;

    public RecuperarContraseniaFormDTO() {}

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
