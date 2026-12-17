package ar.edu.utn.frba.ddsi.autenticacion.services;

import ar.edu.utn.frba.ddsi.autenticacion.dto.Auth.RegistroResponseDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.Auth.RegistroTemporalResponseDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.Auth.UsuarioResponseDTO;
import ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.autenticacion.models.PermisosPorRol;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.EstadoUsuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.Permiso;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.RefreshTokensRepository;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.common.observabilidad.ObservabilidadAlta;
import java.time.Instant;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class UsuarioService {

    private final UsuariosRepository usuariosRepository;
    private final RefreshTokensRepository refreshTokensRepository;
    private final PasswordEncoder passwordEncoder;
    private final GeneradorContrasenaTemporal generadorContrasenaTemporal;

    public UsuarioService(
            UsuariosRepository usuariosRepository,
            RefreshTokensRepository refreshTokensRepository,
            PasswordEncoder passwordEncoder,
            GeneradorContrasenaTemporal generadorContrasenaTemporal) {
        this.usuariosRepository = usuariosRepository;
        this.refreshTokensRepository = refreshTokensRepository;
        this.passwordEncoder = passwordEncoder;
        this.generadorContrasenaTemporal = generadorContrasenaTemporal;
    }

    public RegistroResponseDTO registrar(String email, String contrasena, RolUsuario rol) {
        return ObservabilidadAlta.actual()
                .etapa(
                        "persistir_cuenta",
                        rol.name().toLowerCase(java.util.Locale.ROOT),
                        () -> {
                            if (usuariosRepository.existeConEmail(email)) {
                                throw new BusinessRuleException(
                                        "Ya existe un usuario registrado con ese correo");
                            }

                            Usuario usuario =
                                    new Usuario(
                                            email,
                                            passwordEncoder.encode(contrasena),
                                            rol,
                                            EstadoUsuario.PENDIENTE);
                            PermisosPorRol.baseDe(rol).forEach(usuario::agregarPermiso);

                            Usuario guardado = usuariosRepository.guardar(usuario);
                            ObservabilidadAlta.identificarUsuario(guardado.getId());
                            LogNegocio.info(
                                    log,
                                    "Cuenta creada: usuarioId={}, rol={}",
                                    guardado.getId(),
                                    rol);
                            return new RegistroResponseDTO(guardado.getId());
                        });
    }

    /**
     * Alta de una cuenta cuya contraseña genera el servicio, para los registros que crea un
     * administrador. El usuario queda PENDIENTE, igual que en el alta publica: lo activa el
     * Servicio de Donaciones recien persiste el perfil y confirma que la operacion llego a destino.
     *
     * <p>La contraseña se devuelve en claro una sola vez porque hay que entregarla al titular. Solo
     * se persiste su version hasheada.
     *
     * @return el id de la cuenta creada y la contraseña temporal para comunicarle al titular
     */
    public RegistroTemporalResponseDTO registrarConContrasenaTemporal(
            String email, RolUsuario rol) {
        return ObservabilidadAlta.actual()
                .etapa(
                        "persistir_cuenta",
                        rol.name().toLowerCase(java.util.Locale.ROOT),
                        () -> {
                            if (usuariosRepository.existeConEmail(email)) {
                                throw new BusinessRuleException(
                                        "Ya existe un usuario registrado con ese correo");
                            }

                            String contrasenaTemporal = generadorContrasenaTemporal.generar();
                            Usuario usuario =
                                    new Usuario(
                                            email,
                                            passwordEncoder.encode(contrasenaTemporal),
                                            rol,
                                            EstadoUsuario.PENDIENTE);
                            PermisosPorRol.baseDe(rol).forEach(usuario::agregarPermiso);

                            Usuario guardado = usuariosRepository.guardar(usuario);
                            ObservabilidadAlta.identificarUsuario(guardado.getId());
                            LogNegocio.info(
                                    log,
                                    "Cuenta creada: usuarioId={}, rol={}",
                                    guardado.getId(),
                                    rol);
                            return new RegistroTemporalResponseDTO(
                                    guardado.getId(), contrasenaTemporal);
                        });
    }

    public Usuario crearAdmin(String email, String contrasena) {
        if (usuariosRepository.existeConEmail(email)) {
            throw new BusinessRuleException("Ya existe un usuario registrado con ese correo");
        }

        Usuario admin =
                new Usuario(
                        email,
                        passwordEncoder.encode(contrasena),
                        RolUsuario.ADMINISTRADOR,
                        EstadoUsuario.ACTIVO);
        PermisosPorRol.baseDe(RolUsuario.ADMINISTRADOR).forEach(admin::agregarPermiso);

        Usuario guardado = usuariosRepository.guardar(admin);
        LogNegocio.info(
                log, "Cuenta creada: usuarioId={}, rol={}", guardado.getId(), guardado.getRol());
        return guardado;
    }

    public UsuarioResponseDTO activar(Long id) {
        return ObservabilidadAlta.actual()
                .etapa(
                        "activar_cuenta",
                        "cuenta",
                        () -> {
                            Usuario usuario = buscar(id);
                            boolean yaActivo = usuario.getEstado() == EstadoUsuario.ACTIVO;
                            usuario.activar();
                            Usuario guardado = usuariosRepository.guardar(usuario);
                            ObservabilidadAlta.identificarUsuario(guardado.getId());
                            if (!yaActivo)
                                LogNegocio.info(log, "Cuenta activada: usuarioId={}", id);
                            return toResponse(guardado);
                        });
    }

    /**
     * Cambia la contraseña del usuario que inició sesión. Pide la actual para que una sesión
     * abierta en otra computadora no alcance para quedarse con la cuenta.
     */
    public void cambiarContrasena(Long id, String contrasenaActual, String contrasenaNueva) {
        Usuario usuario = buscar(id);
        if (!passwordEncoder.matches(contrasenaActual, usuario.getContrasenaHasheada())) {
            throw new BusinessRuleException("La contraseña actual no es correcta");
        }
        if (passwordEncoder.matches(contrasenaNueva, usuario.getContrasenaHasheada())) {
            throw new BusinessRuleException(
                    "La nueva contraseña tiene que ser distinta de la actual");
        }
        usuario.cambiarContrasena(passwordEncoder.encode(contrasenaNueva));
        usuariosRepository.guardar(usuario);
        LogNegocio.info(log, "Contraseña cambiada: usuarioId={}", id);
    }

    public void eliminar(Long id) {
        eliminarCuenta(id);
        LogNegocio.info(log, "Cuenta eliminada: usuarioId={}", id);
    }

    private void eliminarCuenta(Long id) {
        Usuario usuario = buscar(id);
        refreshTokensRepository.eliminarPorUsuario(usuario.getId());
        usuariosRepository.eliminar(usuario.getId());
    }

    public Usuario buscar(Long id) {
        return usuariosRepository
                .buscarPorId(id)
                .orElseThrow(() -> new NotFoundException("No se encontro un usuario con ese id"));
    }

    /**
     * Da de baja los usuarios que quedaron PENDIENTE y que ya superaron el corte, es decir los que
     * el Servicio de Donaciones nunca confirmed. Un usuario activo nunca se toca, por mas viejo que
     * sea.
     *
     * @return cuantos usuarios fueron eliminados
     */
    public int eliminarPendientesVencidos(Instant limite) {
        List<Usuario> vencidos =
                usuariosRepository.buscarPendientesVencidos(EstadoUsuario.PENDIENTE, limite);

        vencidos.forEach(usuario -> eliminarCuenta(usuario.getId()));

        return vencidos.size();
    }

    public UsuarioResponseDTO toResponse(Usuario usuario) {
        List<Permiso> permisos = List.copyOf(usuario.getPermisos());
        return new UsuarioResponseDTO(
                usuario.getId(), usuario.getEmail(), usuario.getRol(), permisos);
    }
}
