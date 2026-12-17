package ar.edu.utn.frba.ddsi.autenticacion.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UsuariosLoteTest {
    @Autowired UsuariosLoteService service;
    @Autowired UsuarioService usuarios;
    @Autowired UsuariosRepository repo;
    @Autowired MockMvc mvc;

    Lotes.Cuenta cuenta(String clave) {
        return new Lotes.Cuenta(
                clave, UUID.randomUUID() + "@ejemplo.com", "inicial123", "DONANTE_HUMANO");
    }

    @Test
    void repetirAltaDevuelveMismoIdYConflictosNoReviertenOtrosRegistros() {
        var a = cuenta("csv:" + UUID.randomUUID());
        var b = cuenta("csv:" + UUID.randomUUID());
        var r = service.crear(List.of(a, b));
        assertTrue(r.stream().allMatch(Lotes.Resultado::exito));
        assertEquals(r, service.crear(List.of(a, b)));
        var conflicto = new Lotes.Cuenta(a.clave(), b.email(), a.contrasena(), a.rol());
        var c = cuenta("csv:" + UUID.randomUUID());
        var parcial = service.crear(List.of(conflicto, c));
        assertFalse(parcial.getFirst().exito());
        assertTrue(parcial.getLast().exito());
        var emailAjeno =
                new Lotes.Cuenta("csv:" + UUID.randomUUID(), a.email(), a.contrasena(), a.rol());
        assertFalse(service.crear(List.of(emailAjeno)).getFirst().exito());
        assertFalse(repo.findById(r.getFirst().usuarioAuthId()).orElseThrow().estaActivo());
        var activacion = new Lotes.Activacion(a.clave(), r.getFirst().usuarioAuthId());
        assertTrue(service.activar(List.of(activacion)).getFirst().exito());
        assertTrue(service.activar(List.of(activacion)).getFirst().exito());
        assertFalse(
                service.activar(
                                List.of(
                                        new Lotes.Activacion(
                                                a.clave(), r.getLast().usuarioAuthId())))
                        .getFirst()
                        .exito());
    }

    @Test
    void conservaHashesDistintosPorCuentaYRechazaReintentosConOtraContrasena() {
        var a = cuenta("csv:" + UUID.randomUUID());
        var b = cuenta("csv:" + UUID.randomUUID());
        var resultados = service.crear(List.of(a, b));
        var primero = repo.findById(resultados.getFirst().usuarioAuthId()).orElseThrow();
        var segundo = repo.findById(resultados.getLast().usuarioAuthId()).orElseThrow();
        assertNotEquals(primero.getContrasenaHasheada(), segundo.getContrasenaHasheada());
        var encoder = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
        assertTrue(encoder.matches(a.contrasena(), primero.getContrasenaHasheada()));
        assertTrue(encoder.matches(b.contrasena(), segundo.getContrasenaHasheada()));
        var incompatible = new Lotes.Cuenta(a.clave(), a.email(), "otra-contrasena", a.rol());
        assertFalse(service.crear(List.of(incompatible)).getFirst().exito());
    }

    @Test
    void limpiezaNoBorraCuentasPendientesDeImportacion() {
        var c = cuenta("csv:" + UUID.randomUUID());
        long id = service.crear(List.of(c)).getFirst().usuarioAuthId();
        var u = repo.findById(id).orElseThrow();
        u.setCreadoEn(Instant.now().minusSeconds(10 * 86400));
        repo.save(u);
        assertTrue(
                repo
                        .buscarPendientesVencidos(u.getEstado(), Instant.now().minusSeconds(86400))
                        .stream()
                        .noneMatch(x -> x.getId() == id));
        usuarios.eliminarPendientesVencidos(Instant.now().minusSeconds(86400));
        assertTrue(repo.existsById(id));
    }

    @Test
    void contratoHttpExigeTokenLimitaLoteYDevuelveResultadosIndividuales() throws Exception {
        String body =
                "[{\"clave\":\"csv:"
                        + UUID.randomUUID()
                        + "\",\"email\":\"invalido\",\"contrasena\":\"inicial123\",\"rol\":\"DONANTE_HUMANO\"}]";
        mvc.perform(post("/auth/users/lote").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(
                        post("/auth/users/lote")
                                .header("X-Internal-Token", "auth-internal-test-secret")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].exito").value(false));
        mvc.perform(
                        post("/auth/users/lote")
                                .header("X-Internal-Token", "auth-internal-test-secret")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("[]"))
                .andExpect(status().isBadRequest());
        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () ->
                        service.crear(
                                java.util.stream.IntStream.range(0, 251)
                                        .mapToObj(n -> cuenta("csv:" + n))
                                        .toList()));
    }
}
