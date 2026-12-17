package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.constraints.Email;

/**
 * Representante de un donante jurídico o de una entidad beneficiaria.
 *
 * <p>El backend guarda del representante su usuario de autenticación y sus medios de contacto (el
 * nombre y apellido no forman parte del contrato), así que el formulario pide correo y teléfono.
 */
public class RepresentanteFormDTO {

    @Email(message = "Ingresá un correo electrónico válido")
    private String email;

    private String telefono;

    public RepresentanteFormDTO() {}

    /** Un representante es válido con correo o teléfono (el backend exige al menos un medio). */
    public boolean tieneAlgunMedio() {
        return (email != null && !email.isBlank()) || (telefono != null && !telefono.isBlank());
    }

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
