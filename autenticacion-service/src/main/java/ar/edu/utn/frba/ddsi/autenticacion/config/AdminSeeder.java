package ar.edu.utn.frba.ddsi.autenticacion.config;

import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.autenticacion.services.UsuarioService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class AdminSeeder implements CommandLineRunner {

    private final UsuarioService usuarioService;
    private final UsuariosRepository usuariosRepository;
    private final AdminProperties properties;

    public AdminSeeder(
            UsuarioService usuarioService,
            UsuariosRepository usuariosRepository,
            AdminProperties properties) {
        this.usuarioService = usuarioService;
        this.usuariosRepository = usuariosRepository;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (properties.email() == null
                || properties.email().isBlank()
                || properties.password() == null
                || properties.password().isBlank()) {
            return;
        }

        if (usuariosRepository.buscarPorEmail(properties.email()).isPresent()) {
            return;
        }

        usuarioService.crearAdmin(properties.email(), properties.password());
    }
}
