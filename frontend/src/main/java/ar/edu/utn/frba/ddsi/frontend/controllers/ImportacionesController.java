package ar.edu.utn.frba.ddsi.frontend.controllers;

import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/ingresos/importaciones")
public class ImportacionesController {
    private final DonacionesRestClient client;

    public ImportacionesController(DonacionesRestClient client) {
        this.client = client;
    }

    @GetMapping
    public String historial(@RequestParam(defaultValue = "0") int page, Model model) {
        cargarHistorial(page, model);
        return "admin/importaciones";
    }

    @GetMapping("/fragmento")
    public String historialFragmento(@RequestParam(defaultValue = "0") int page, Model model) {
        cargarHistorial(page, model);
        return "admin/importaciones :: seguimiento";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable UUID id, Model model) {
        cargarDetalle(id, model);
        return "admin/importacion-detalle";
    }

    @GetMapping("/{id}/fragmento")
    public String detalleFragmento(@PathVariable UUID id, Model model) {
        cargarDetalle(id, model);
        return "admin/importacion-detalle :: seguimiento";
    }

    private void cargarHistorial(int page, Model model) {
        model.addAttribute("cssAdicional", "admin.css");
        model.addAttribute("historial", client.listarImportaciones(page));
    }

    private void cargarDetalle(UUID id, Model model) {
        model.addAttribute("cssAdicional", "admin.css");
        model.addAttribute("importacion", client.obtenerImportacion(id));
    }
}
