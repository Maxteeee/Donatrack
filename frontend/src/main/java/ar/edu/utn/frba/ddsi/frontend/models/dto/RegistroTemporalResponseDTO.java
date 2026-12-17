package ar.edu.utn.frba.ddsi.frontend.models.dto;

/**
 * Respuesta de POST /auth/users con la cuenta creada por el administrador: el id de la cuenta y la
 * contraseña temporal, que vuelve en claro y hay que mostrarle al titular una sola vez.
 */
public record RegistroTemporalResponseDTO(Long usuarioAuthId, String contrasenaTemporal) {}
