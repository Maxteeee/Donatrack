package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class LoginFormDTO {

    @NotBlank(message = "Ingresá tu correo electrónico")
    @Email(message = "Ingresá un correo electrónico válido")
    private String email;

    @NotBlank(message = "Ingresá tu contraseña")
    private String contrasenia;

    private boolean recordarme;

    public LoginFormDTO() {}

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getContrasenia() {
        return contrasenia;
    }

    public void setContrasenia(String contrasenia) {
        this.contrasenia = contrasenia;
    }

    public boolean isRecordarme() {
        return recordarme;
    }

    public void setRecordarme(boolean recordarme) {
        this.recordarme = recordarme;
    }
}
