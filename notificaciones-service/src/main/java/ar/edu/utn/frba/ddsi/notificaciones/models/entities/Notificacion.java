package ar.edu.utn.frba.ddsi.notificaciones.models.entities;

import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "notificacion",
        indexes =
                @jakarta.persistence.Index(
                        name = "idx_notificacion_destinatario_fecha",
                        columnList = "destinatario_tipo,destinatario_id,fecha_emision,id"))
@Getter
@Setter
@NoArgsConstructor
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", unique = true, length = 36)
    private String eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "destinatario_tipo", nullable = false, length = 32)
    private TipoDestinatario destinatarioTipo;

    @Column(name = "destinatario_id", nullable = false)
    private Long destinatarioId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contacto_id")
    private Contacto contacto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medio_id")
    private MedioContacto medio;

    @Column(name = "mensaje", nullable = false, columnDefinition = "TEXT")
    private String mensaje;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 40)
    private TipoNotificacion tipo;

    @Column(name = "titulo", nullable = false)
    private String titulo;

    @Column(name = "fecha_emision", nullable = false)
    private Instant fechaEmision;

    @Column(name = "leida", nullable = false)
    private Boolean leida;

    @Column(name = "enviada", nullable = false)
    private Boolean enviada;

    public Notificacion(
            TipoDestinatario destinatarioTipo,
            Long destinatarioId,
            TipoNotificacion tipo,
            String titulo,
            String mensaje,
            Instant fechaEmision) {
        if (destinatarioTipo == null || destinatarioId == null || destinatarioId <= 0) {
            throw new BusinessRuleException("La identidad del destinatario es obligatoria");
        }
        this.destinatarioTipo = destinatarioTipo;
        this.destinatarioId = destinatarioId;
        if (mensaje == null || mensaje.isBlank()) {
            throw new BusinessRuleException("El mensaje a enviar no puede estar vacío");
        }

        if (tipo == null || titulo == null || titulo.isBlank() || fechaEmision == null) {
            throw new BusinessRuleException("El tipo, título y fecha de emisión son obligatorios");
        }

        this.tipo = tipo;
        this.titulo = titulo;
        this.fechaEmision = fechaEmision;
        this.mensaje = mensaje;
        this.leida = false;
        this.enviada = false;
    }

    /** Compatibilidad para estrategias que ya reciben un medio seleccionado. */
    public Notificacion(
            Contacto contacto,
            MedioContacto medio,
            TipoNotificacion tipo,
            String titulo,
            String mensaje,
            Instant fechaEmision) {
        this(
                contacto == null ? null : contacto.getDestinatarioTipo(),
                contacto == null ? null : contacto.getDestinatarioId(),
                tipo,
                titulo,
                mensaje,
                fechaEmision);
        this.contacto = contacto;
        this.medio = medio;
    }

    public void marcarComoEnviada() {
        this.enviada = true;
    }
}
