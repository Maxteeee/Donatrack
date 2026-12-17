package ar.edu.utn.frba.ddsi.autenticacion.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.EstadoUsuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.Permiso;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.RolUsuario;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class UsuarioTest {

    private static Usuario nuevoUsuario() {
        return new Usuario(
                "Juan@Donatrack.com", "hash", RolUsuario.DONANTE_HUMANO, EstadoUsuario.PENDIENTE);
    }

    @Test
    void normalizaElEmailYNacePendiente() {
        Usuario usuario = nuevoUsuario();

        assertEquals("juan@donatrack.com", usuario.getEmail());
        assertEquals(EstadoUsuario.PENDIENTE, usuario.getEstado());
        assertFalse(usuario.estaActivo());
    }

    @Test
    void registraElMomentoDeCreacion() {
        Instant antes = Instant.now();

        Usuario usuario = nuevoUsuario();

        assertNotNull(usuario.getCreadoEn());
        assertFalse(usuario.getCreadoEn().isBefore(antes.minusSeconds(1)));
        assertFalse(usuario.getCreadoEn().isAfter(Instant.now().plusSeconds(1)));
    }

    @Test
    void agregarPermisoNoRepite() {
        Usuario usuario = nuevoUsuario();

        usuario.agregarPermiso(Permiso.GESTIONAR_DONACIONES);
        usuario.agregarPermiso(Permiso.GESTIONAR_DONACIONES);

        assertEquals(1, usuario.getPermisos().size());
        assertTrue(usuario.tienePermiso(Permiso.GESTIONAR_DONACIONES));
    }

    @Test
    void activarCambiaElEstado() {
        Usuario usuario = nuevoUsuario();

        usuario.activar();

        assertEquals(EstadoUsuario.ACTIVO, usuario.getEstado());
        assertTrue(usuario.estaActivo());
    }

    @Test
    void rechazaEmailVacio() {
        assertThrows(
                BusinessRuleException.class,
                () -> new Usuario(" ", "hash", RolUsuario.DONANTE_HUMANO, null));
    }

    @Test
    void rechazaContrasenaHasheadaVacia() {
        assertThrows(
                BusinessRuleException.class,
                () -> new Usuario("a@b.com", "", RolUsuario.DONANTE_HUMANO, null));
    }

    @Test
    void rechazaRolVacio() {
        assertThrows(BusinessRuleException.class, () -> new Usuario("a@b.com", "hash", null, null));
    }
}
