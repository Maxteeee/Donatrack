package ar.edu.utn.frba.ddsi.notificaciones.controllers;

import ar.edu.utn.frba.ddsi.notificaciones.dto.SincronizarContactoRequest;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificadorService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Contactos", description = "Endpoints para la gestion de contactos de destinatarios")
@RequestMapping("/contactos")
public class ContactoController {

    private final NotificadorService notificadorService;

    public ContactoController(NotificadorService notificadorService) {
        this.notificadorService = notificadorService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<String> registrarContacto(
            @Valid @RequestBody SincronizarContactoRequest contacto) {
        notificadorService.registrarContacto(contacto);
        return ResponseEntity.status(HttpStatus.CREATED).body("Contacto registrado correctamente.");
    }

    @GetMapping
    public ResponseEntity<List<Contacto>> listarContactos() {
        return ResponseEntity.ok(notificadorService.listarContactos());
    }
}
