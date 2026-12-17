package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class AdminRepresentanteFormDTO {

    @NotBlank(message = "El correo del representante es obligatorio")
    @Email(message = "Ingresá un correo electrónico válido")
    private String email;

    private String telefono;

    public AdminRepresentanteFormDTO() {}

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }
}
