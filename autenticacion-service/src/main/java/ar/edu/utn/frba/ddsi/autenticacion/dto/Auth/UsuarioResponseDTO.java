package ar.edu.utn.frba.ddsi.autenticacion.dto.Auth;

import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.Permiso;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.RolUsuario;
import java.util.List;

public record UsuarioResponseDTO(Long id, String email, RolUsuario rol, List<Permiso> permisos) {}
