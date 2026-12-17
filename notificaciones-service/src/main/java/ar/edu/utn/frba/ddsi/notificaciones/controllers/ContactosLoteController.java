package ar.edu.utn.frba.ddsi.notificaciones.controllers;

import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import ar.edu.utn.frba.ddsi.notificaciones.services.ContactosLoteService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
public class ContactosLoteController {
    private final ContactosLoteService service;

    public ContactosLoteController(ContactosLoteService service) {
        this.service = service;
    }

    @PostMapping("/contactos/lote")
    public List<Lotes.Resultado> sincronizar(@RequestBody List<Lotes.Contacto> registros) {
        return service.sincronizar(registros);
    }
}
