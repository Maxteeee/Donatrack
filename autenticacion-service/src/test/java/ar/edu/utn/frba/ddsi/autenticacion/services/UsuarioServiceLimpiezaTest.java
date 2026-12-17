package ar.edu.utn.frba.ddsi.autenticacion.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.ddsi.autenticacion.dto.Auth.RegistroResponseDTO;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.EstadoUsuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.Permiso;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class UsuarioServiceLimpiezaTest {

    private static final int HORAS = 24;

    /**
     * El scheduler siempre pasa un limite fija de "ahora menos N horas". Los tests usan el mismo
     * criterio para aislarse de los usuarios PENDIENTE que dejan las otras clases de test sobre la
     * base compartida del contexto Spring.
     */
    private static final Instant CORTE = Instant.now().minus(HORAS, ChronoUnit.HOURS);

    @Autowired private UsuarioService usuarioService;
    @Autowired private UsuariosRepository usuariosRepository;

    private String emailUnico() {
        return "limpieza-" + UUID.randomUUID() + "@donatrack.com";
    }

    private Usuario guardar(String email, EstadoUsuario estado, int horasAntesDelCorte) {
        Usuario usuario = new Usuario(email, "hash", RolUsuario.DONANTE_HUMANO, estado);
        usuario.setCreadoEn(CORTE.minus(horasAntesDelCorte, ChronoUnit.HOURS));
        usuario.agregarPermiso(Permiso.GESTIONAR_DONACIONES);

        return usuariosRepository.guardar(usuario);
    }

    private boolean existe(Long id) {
        return usuariosRepository.buscarPorId(id).isPresent();
    }

    @Test
    void eliminaLosPendientesQueSuperanElCorte() {
        Usuario vencido = guardar(emailUnico(), EstadoUsuario.PENDIENTE, 1);

        int eliminados = usuarioService.eliminarPendientesVencidos(CORTE);

        assertEquals(1, eliminados);
        assertFalse(existe(vencido.getId()));
    }

    @Test
    void noEliminaPendientesDentroDelCorte() {
        Usuario vigente = guardar(emailUnico(), EstadoUsuario.PENDIENTE, -1);

        int eliminados = usuarioService.eliminarPendientesVencidos(CORTE);

        assertEquals(0, eliminados);
        assertTrue(existe(vigente.getId()));
    }

    @Test
    void noEliminaUsuariosActivosAunqueSeanMuyViejos() {
        Usuario activoViejo = guardar(emailUnico(), EstadoUsuario.ACTIVO, 10_000);

        usuarioService.eliminarPendientesVencidos(CORTE);

        assertTrue(existe(activoViejo.getId()));
    }

    @Test
    void eliminaSoloLosPendientesVencidosYDejaIntactosLosOtros() {
        Usuario pendienteVencido = guardar(emailUnico(), EstadoUsuario.PENDIENTE, 2);
        Usuario pendienteVigente = guardar(emailUnico(), EstadoUsuario.PENDIENTE, -3);
        Usuario activoViejo = guardar(emailUnico(), EstadoUsuario.ACTIVO, 500);

        int eliminados = usuarioService.eliminarPendientesVencidos(CORTE);

        assertEquals(1, eliminados);
        assertFalse(existe(pendienteVencido.getId()));
        assertTrue(existe(pendienteVigente.getId()));
        assertTrue(existe(activoViejo.getId()));
    }

    @Test
    void devuelveCeroCuandoNoHayNadaParaLimpiar() {
        assertEquals(
                0,
                usuarioService.eliminarPendientesVencidos(
                        Instant.now().minus(100_000, ChronoUnit.HOURS)));
    }

    @Test
    void elEmailQuedaLibreParaReusarseDespuesDeLaLimpieza() {
        String email = emailUnico();
        Usuario pendienteVencido = guardar(email, EstadoUsuario.PENDIENTE, 3);

        usuarioService.eliminarPendientesVencidos(CORTE);

        RegistroResponseDTO nuevo =
                usuarioService.registrar(email, "contrasena123", RolUsuario.DONANTE_HUMANO);

        assertNotNull(nuevo.usuarioAuthId());
        assertNotEquals(pendienteVencido.getId(), nuevo.usuarioAuthId());
    }

    @Test
    void elUsuarioRegistradoQuedaPendienteConSusPermisosBase() {
        RegistroResponseDTO registro =
                usuarioService.registrar(
                        emailUnico(),
                        "contrasena123",
                        RolUsuario.REPRESENTANTE_ENTIDAD_BENEFICIARIA);

        Usuario usuario = usuarioService.buscar(registro.usuarioAuthId());

        assertEquals(EstadoUsuario.PENDIENTE, usuario.getEstado());
        assertTrue(usuario.getPermisos().contains(Permiso.GESTIONAR_NECESIDADES));
        assertNotNull(usuario.getCreadoEn());
    }

    @Test
    void registraLosPermisosBaseDelRolAlCrearElAdministrador() {
        Usuario admin =
                usuarioService.crearAdmin(
                        "admin-limpieza-" + UUID.randomUUID() + "@donatrack.com", "admin1234");

        assertEquals(RolUsuario.ADMINISTRADOR, admin.getRol());
        assertTrue(admin.getPermisos().contains(Permiso.GESTIONAR_USUARIOS));
        assertNotNull(admin.getCreadoEn());
    }
}
