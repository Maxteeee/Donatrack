package ar.edu.utn.frba.ddsi.logisticaservice.services;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.NotificacionEntregaRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Donacion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Entrega;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.TipoNotificacion;
import ar.edu.utn.frba.ddsi.logisticaservice.services.ports.DonacionesPort;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class NotificacionService {
    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private final DonacionesPort donacionesPort;

    public void notificarNoSatisfactoria(Entrega entrega, String motivo) {
        emitir(
                entrega,
                TipoNotificacion.ENTREGA_FALLIDA,
                "Entrega no recibida",
                formateo(
                        entrega,
                        "La entrega no pudo satisfacerse. Donaciones: "
                                + numerosDeDonaciones(entrega)
                                + ". Motivo: "
                                + motivo.replace("%", "%%")
                                + ". Comprobante: #ENT-%s. Fecha: %s, Hora: %s. Camión: %s."));
    }

    public void notificarRealizadaConExito(Entrega entrega) {
        emitir(
                entrega,
                TipoNotificacion.RECEPCION_CONFIRMADA,
                "Recepción confirmada",
                formateo(
                        entrega,
                        "Entrega realizada con éxito. Comprobante: #ENT-%s. Fecha: %s, Hora: %s. Camión: %s. ¡Gracias por colaborar!"));
    }

    public void notificarInicioDeRuta(Entrega entrega) {
        emitir(
                entrega,
                TipoNotificacion.EN_CAMINO,
                "Donación en camino",
                "El camión ya inició la ruta que contiene tu donación. "
                        + "Podés seguirlo desde el mapa de seguimiento: "
                        + "/donante/mapa-seguimiento o /entidad-beneficiaria/mapa-seguimiento.");
    }

    private void emitir(Entrega entrega, TipoNotificacion tipo, String titulo, String mensaje) {
        var ids = entrega.getDonaciones().stream().map(Donacion::getDonacionId).distinct().toList();
        donacionesPort.enviarNotificacionDeEntrega(
                new NotificacionEntregaRequestDTO(
                        ids,
                        entrega.getEntidad().getIdExterno(),
                        tipo,
                        titulo,
                        mensaje,
                        Instant.now()));
    }

    private String numerosDeDonaciones(Entrega entrega) {
        return entrega.getDonaciones().stream()
                .map(Donacion::getDonacionId)
                .distinct()
                .map(id -> "#" + id)
                .collect(Collectors.joining(", "));
    }

    private String formateo(Entrega entrega, String formato) {
        return String.format(
                formato,
                entrega.getId(),
                LocalDate.now(ZONA).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                LocalTime.now(ZONA)
                        .truncatedTo(ChronoUnit.MINUTES)
                        .format(DateTimeFormatter.ofPattern("HH:mm")),
                entrega.getCamionId());
    }
}
