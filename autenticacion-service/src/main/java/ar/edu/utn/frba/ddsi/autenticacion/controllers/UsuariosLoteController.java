package ar.edu.utn.frba.ddsi.autenticacion.controllers;

import ar.edu.utn.frba.ddsi.autenticacion.services.UsuariosLoteService;
import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth/users/lote")
public class UsuariosLoteController {
    private final UsuariosLoteService service;

    public UsuariosLoteController(UsuariosLoteService service) {
        this.service = service;
    }

    @PostMapping
    public List<Lotes.Resultado> crear(@RequestBody List<Lotes.Cuenta> registros) {
        return service.crear(registros);
    }

    @PatchMapping("/activar")
    public List<Lotes.Resultado> activar(@RequestBody List<Lotes.Activacion> registros) {
        return service.activar(registros);
    }
}
