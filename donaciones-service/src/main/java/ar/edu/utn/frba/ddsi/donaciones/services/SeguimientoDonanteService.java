package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.*;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.ValidationException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EnTraslado;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SeguimientoDonanteService {
    private static final int TAMANIO_PAGINA = 20;
    private final DonacionSegmentadaRepository donaciones;
    private final DonanteRepository donantes;
    private final ZoneId zonaOrigen;

    public SeguimientoDonanteService(
            DonacionSegmentadaRepository donaciones,
            DonanteRepository donantes,
            @Value("${app.seguimiento.zona-origen:}") String zonaOrigen) {
        this.donaciones = donaciones;
        this.donantes = donantes;
        this.zonaOrigen = zonaOrigen.isBlank() ? ZoneId.systemDefault() : ZoneId.of(zonaOrigen);
    }

    public List<SeguimientoSegmentoDTO> obtenerTraslados(Long donanteId) {
        comprobarDonante(donanteId);
        return donaciones.buscarParaSeguimiento(donanteId, new EnTraslado()).stream()
                .map(
                        d ->
                                new SeguimientoSegmentoDTO(
                                        d.getId(),
                                        d.getSubCategoria().getNombre(),
                                        d.getEntidadAsignada() == null
                                                ? null
                                                : d.getEntidadAsignada().getId(),
                                        d.getEntidadAsignada() == null
                                                ? null
                                                : d.getEntidadAsignada().getRazonSocial()))
                .toList();
    }

    public SeguimientoPaginaDTO obtenerEventos(Long donanteId, String cursor) {
        comprobarDonante(donanteId);
        LocalDateTime fechaAntes = null;
        Long idAntes = null;
        if (cursor != null && !cursor.isBlank()) {
            try {
                String[] partes =
                        new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8)
                                .split("\\|", -1);
                if (partes.length != 2) throw new IllegalArgumentException();
                fechaAntes = LocalDateTime.parse(partes[0]);
                idAntes = Long.valueOf(partes[1]);
                if (idAntes <= 0) throw new IllegalArgumentException();
            } catch (IllegalArgumentException | java.time.format.DateTimeParseException ex) {
                throw new ValidationException("Cursor de historial inválido");
            }
        }
        var filas =
                donaciones.buscarEventosSeguimiento(
                        donanteId, fechaAntes, idAntes, PageRequest.of(0, TAMANIO_PAGINA + 1));
        var visibles = filas.stream().limit(TAMANIO_PAGINA).toList();
        var eventos =
                visibles.stream()
                        .map(
                                e ->
                                        new SeguimientoEventoResponseDTO(
                                                e.getId(),
                                                e.getDonacionSegmentadaId(),
                                                switch (e.getEstadoNuevo()) {
                                                    case "EnTraslado" -> "INICIO";
                                                    case "Entregada" -> "ENTREGADA";
                                                    case "EntregaFallida" -> "NO_ENTREGADA";
                                                    default ->
                                                            throw new IllegalStateException(
                                                                    "Transición fuera del contrato de seguimiento");
                                                },
                                                e.getFecha().atZone(zonaOrigen).toOffsetDateTime(),
                                                e.getMotivo()))
                        .toList();
        boolean hayMas = filas.size() > TAMANIO_PAGINA;
        String siguiente = null;
        if (hayMas) {
            var ultimo = visibles.getLast();
            siguiente =
                    Base64.getUrlEncoder()
                            .withoutPadding()
                            .encodeToString(
                                    (ultimo.getFecha() + "|" + ultimo.getId())
                                            .getBytes(StandardCharsets.UTF_8));
        }
        return new SeguimientoPaginaDTO(eventos, siguiente, hayMas);
    }

    private void comprobarDonante(Long id) {
        if (!donantes.existsById(id))
            throw new NotFoundException("Donante no encontrado con id: " + id);
    }
}
