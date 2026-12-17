package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.*;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importaciones.Importacion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.ImportacionRepository;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
public class ImportacionDonantesService {
    private final ImportacionRepository importaciones;

    public ImportacionDonantesService(ImportacionRepository importaciones) {
        this.importaciones = importaciones;
    }

    @Transactional
    public ImportacionDonantesResponseDTO importar(String nombre, byte[] archivo) {
        if (archivo == null || archivo.length == 0)
            throw new BusinessRuleException("El archivo CSV está vacío");
        if (archivo.length > 10 * 1024 * 1024)
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "El límite es 10 MB");
        if (nombre == null || !nombre.toLowerCase(Locale.ROOT).endsWith(".csv"))
            throw new BusinessRuleException("El archivo debe ser CSV");
        String seguro = nombre.replace('\\', '/');
        seguro = seguro.substring(seguro.lastIndexOf('/') + 1);
        if (seguro.length() > 255)
            throw new BusinessRuleException("El nombre del archivo es demasiado largo");
        Importacion i = new Importacion();
        i.setNombre(seguro);
        i.setContenido(archivo);
        importaciones.save(i);
        LogNegocio.info(
                log,
                "Importación recibida: importacionId={}, estado={}, bytes={}",
                i.getId(),
                i.getEstado(),
                archivo.length);
        return new ImportacionDonantesResponseDTO(i.getId(), i.getEstado());
    }

    @Transactional(readOnly = true)
    public ImportacionResumen obtener(UUID id) {
        return importaciones
                .findResumenById(id)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Importación inexistente"));
    }

    public record Historial(
            List<ImportacionResumen> contenido,
            int pagina,
            int totalPaginas,
            long totalElementos) {}

    @Transactional(readOnly = true)
    public Historial listar(int pagina, int cantidad) {
        Page<ImportacionResumen> p =
                importaciones.findAllResumenBy(
                        PageRequest.of(
                                Math.max(0, pagina),
                                Math.min(100, Math.max(1, cantidad)),
                                Sort.by(Sort.Direction.DESC, "creadaEn", "id")));
        return new Historial(
                p.getContent(), p.getNumber(), p.getTotalPages(), p.getTotalElements());
    }
}
