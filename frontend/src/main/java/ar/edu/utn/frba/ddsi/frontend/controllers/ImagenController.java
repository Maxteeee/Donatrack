package ar.edu.utn.frba.ddsi.frontend.controllers;

import ar.edu.utn.frba.ddsi.frontend.services.AlmacenImagenes;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ImagenController {
    private final AlmacenImagenes imagenes;

    public ImagenController(AlmacenImagenes imagenes) {
        this.imagenes = imagenes;
    }

    @GetMapping("/imagenes/{tipo:bienes|entregas}/{nombre}")
    public void leer(
            @PathVariable String tipo, @PathVariable String nombre, HttpServletResponse respuesta)
            throws IOException {
        try (var contenido = imagenes.abrir(tipo, nombre)) {
            respuesta.setContentType(AlmacenImagenes.tipoContenido(nombre));
            respuesta.setHeader("X-Content-Type-Options", "nosniff");
            respuesta.setHeader(
                    "Cache-Control",
                    "bienes".equals(tipo) ? "private, no-store" : "public, max-age=3600");
            contenido.transferTo(respuesta.getOutputStream());
        }
    }
}
