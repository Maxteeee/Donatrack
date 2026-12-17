package ar.edu.utn.frba.ddsi.autenticacion.services;

import ar.edu.utn.frba.ddsi.autenticacion.models.PermisosPorRol;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
public class UsuariosLoteService {
    private final UsuariosRepository usuarios;
    private final PasswordEncoder encoder;
    private final TransactionTemplate tx;

    public UsuariosLoteService(
            UsuariosRepository usuarios,
            PasswordEncoder encoder,
            PlatformTransactionManager manager) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.tx = new TransactionTemplate(manager);
        this.tx.setPropagationBehavior(
                org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public List<Lotes.Resultado> crear(List<Lotes.Cuenta> registros) {
        Lotes.validar(registros);
        long inicio = System.nanoTime();
        Map<String, UsuariosRepository.CuentaImportada> anteriores =
                usuarios
                        .buscarCuentasImportadas(
                                registros.stream().map(Lotes.Cuenta::clave).toList())
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        UsuariosRepository.CuentaImportada::getClave,
                                        cuenta -> cuenta));
        List<String> emails =
                registros.stream()
                        .map(Lotes.Cuenta::email)
                        .filter(Objects::nonNull)
                        .filter(email -> !email.isBlank() && email.length() <= 255)
                        .map(this::normalizarEmail)
                        .distinct()
                        .toList();
        Set<String> ocupados =
                emails.isEmpty()
                        ? new HashSet<>()
                        : new HashSet<>(usuarios.buscarEmailsOcupados(emails));
        long consultasNanos = System.nanoTime() - inicio;
        List<Lotes.Resultado> resultados =
                Lotes.procesar(
                        registros,
                        r -> {
                            Lotes.Resultado resultado =
                                    tx.execute(status -> crearCuenta(r, anteriores, ocupados));
                            // Solo reservar el email localmente después de confirmar la transacción
                            // individual.
                            if (resultado.exito()) ocupados.add(normalizarEmail(r.email()));
                            return resultado;
                        });
        long totalNanos = System.nanoTime() - inicio;
        long exitosos = resultados.stream().filter(Lotes.Resultado::exito).count();
        log.debug(
                "Creación de cuentas por lote: primeraClave={}, registros={}, exitosos={}, conError={}, consultasMs={}, procesamientoMs={}, totalMs={}",
                registros.getFirst().clave(),
                registros.size(),
                exitosos,
                registros.size() - exitosos,
                TimeUnit.NANOSECONDS.toMillis(consultasNanos),
                TimeUnit.NANOSECONDS.toMillis(totalNanos - consultasNanos),
                TimeUnit.NANOSECONDS.toMillis(totalNanos));
        return resultados;
    }

    private Lotes.Resultado crearCuenta(
            Lotes.Cuenta r,
            Map<String, UsuariosRepository.CuentaImportada> anteriores,
            Set<String> ocupados) {
        Lotes.requerir(
                r.email() != null
                        && r.email().length() <= 255
                        && r.email().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"));
        Lotes.requerir(r.contrasena() != null && !r.contrasena().isBlank());
        Lotes.requerir(
                "DONANTE_HUMANO".equals(r.rol())
                        || "REPRESENTANTE_DONANTE_JURIDICO".equals(r.rol()));
        String email = normalizarEmail(r.email());
        String huella = Lotes.huella(email, r.rol());
        var anterior = anteriores.get(r.clave());
        if (anterior != null) {
            Lotes.requerir(
                    huella.equals(anterior.getHuella())
                            && encoder.matches(r.contrasena(), anterior.getContrasenaHasheada()));
            return Lotes.Resultado.ok(r.clave(), anterior.getId());
        }
        Lotes.requerir(!ocupados.contains(email));
        RolUsuario rol = RolUsuario.valueOf(r.rol());
        Usuario u =
                new Usuario(email, encoder.encode(r.contrasena()), rol, EstadoUsuario.PENDIENTE);
        PermisosPorRol.baseDe(rol).forEach(u::agregarPermiso);
        u.setImportacionClave(r.clave());
        u.setImportacionHuella(huella);
        return Lotes.Resultado.ok(r.clave(), usuarios.saveAndFlush(u).getId());
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public List<Lotes.Resultado> activar(List<Lotes.Activacion> registros) {
        return Lotes.procesar(
                registros,
                r ->
                        tx.execute(
                                status -> {
                                    Lotes.requerir(r.usuarioAuthId() != null);
                                    Usuario u =
                                            usuarios.findByImportacionClave(r.clave())
                                                    .orElseThrow(IllegalArgumentException::new);
                                    Lotes.requerir(u.getId().equals(r.usuarioAuthId()));
                                    u.activar();
                                    usuarios.saveAndFlush(u);
                                    return Lotes.Resultado.ok(r.clave(), u.getId());
                                }));
    }
}
