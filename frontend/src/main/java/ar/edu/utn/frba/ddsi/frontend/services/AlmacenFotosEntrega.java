package ar.edu.utn.frba.ddsi.frontend.services;

import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/** Adapta los límites de las entregas al almacén compartido de imágenes. */
@Component
public class AlmacenFotosEntrega {
    public static final int MAXIMO_FOTOS = 5;
    private final AlmacenImagenes imagenes;

    public AlmacenFotosEntrega(AlmacenImagenes imagenes) {
        this.imagenes = imagenes;
    }

    public void validar(List<MultipartFile> fotos) {
        imagenes.validar(fotos, MAXIMO_FOTOS);
    }

    public List<String> guardar(List<MultipartFile> fotos) {
        return imagenes.guardar("entregas", fotos, MAXIMO_FOTOS);
    }

    public void descartar(List<String> urls) {
        imagenes.descartar(urls);
    }
}
