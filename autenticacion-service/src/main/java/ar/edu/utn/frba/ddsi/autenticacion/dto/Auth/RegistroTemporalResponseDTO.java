package ar.edu.utn.frba.ddsi.autenticacion.dto.Auth;

/**
 * Respuesta del alta con contraseña generada por el servicio.
 *
 * <p>{@code contrasenaTemporal} se devuelve una sola vez, en claro, para que el administrador la
 * entregue al titular. Solo se persiste su versión hasheada, nunca este valor.
 */
public record RegistroTemporalResponseDTO(Long usuarioAuthId, String contrasenaTemporal) {}
