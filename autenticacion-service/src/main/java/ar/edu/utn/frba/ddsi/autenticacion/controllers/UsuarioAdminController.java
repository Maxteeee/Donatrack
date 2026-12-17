package ar.edu.utn.frba.ddsi.autenticacion.controllers;

import ar.edu.utn.frba.ddsi.autenticacion.dto.Auth.RegistroTemporalRequestDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.Auth.RegistroTemporalResponseDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.Auth.UsuarioResponseDTO;
import ar.edu.utn.frba.ddsi.autenticacion.services.UsuarioService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@Tag(
        name = "Usuarios",
        description =
                "Endpoints de administracion del ciclo de vida de los usuarios de autenticacion")
@RequestMapping("/auth/users")
public class UsuarioAdminController {

    private final UsuarioService usuarioService;

    public UsuarioAdminController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    /**
     * Crea una cuenta con contraseña generada por el servicio. La usan los registros que inicia un
     * administrador, donde el donante no eligió su contraseña: la respuesta la devuelve en claro
     * para poder comunicársela al titular.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroTemporalResponseDTO registrarConContrasenaTemporal(
            @RequestBody @Valid RegistroTemporalRequestDTO request) {
        return usuarioService.registrarConContrasenaTemporal(request.email(), request.rol());
    }

    @PatchMapping("/{id}/activar")
    public UsuarioResponseDTO activar(@PathVariable @Positive Long id) {
        return usuarioService.activar(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable @Positive Long id) {
        usuarioService.eliminar(id);
    }
}
