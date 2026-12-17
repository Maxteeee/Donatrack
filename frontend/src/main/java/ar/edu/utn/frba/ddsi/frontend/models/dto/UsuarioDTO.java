package ar.edu.utn.frba.ddsi.frontend.models.dto;

import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;

public record UsuarioDTO(
        Long id, String nombre, String apellido, String email, RolUsuario rol, String avatarUrl) {

    public String nombreCompleto() {
        if (sinNombreVisible()) {
            return email == null ? "" : email;
        }
        if (apellido == null || apellido.isBlank()) {
            return nombre;
        }
        if (nombre == null || nombre.isBlank()) {
            return apellido;
        }
        return nombre + " " + apellido;
    }

    public String iniciales() {
        if (sinNombreVisible()) {
            return inicialDeEmail();
        }
        String inicialNombre = (nombre != null && !nombre.isBlank()) ? nombre.substring(0, 1) : "";
        String inicialApellido =
                (apellido != null && !apellido.isBlank()) ? apellido.substring(0, 1) : "";
        return (inicialNombre + inicialApellido).toUpperCase();
    }

    private boolean sinNombreVisible() {
        return (nombre == null || nombre.isBlank()) && (apellido == null || apellido.isBlank());
    }

    private String inicialDeEmail() {
        if (email == null || email.isBlank()) {
            return "";
        }
        int arroba = email.indexOf('@');
        String local = arroba > 0 ? email.substring(0, arroba) : email;
        return local.isEmpty() ? "" : local.substring(0, 1).toUpperCase();
    }
}
