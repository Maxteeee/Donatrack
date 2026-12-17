package ar.edu.utn.frba.ddsi.notificaciones.models.entities;

import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessRuleException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "contacto",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_contacto_destinatario",
                        columnNames = {"destinatario_tipo", "destinatario_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Contacto {
    /** Clave interna de Notificaciones; no es el ID de donante, entidad o auth. */
    @Column(name = "importacion_clave", unique = true, length = 100)
    private String importacionClave;

    @Column(name = "importacion_huella", length = 64)
    private String importacionHuella;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userID;

    @Enumerated(EnumType.STRING)
    @Column(name = "destinatario_tipo", nullable = false, length = 32)
    private TipoDestinatario destinatarioTipo;

    @Column(name = "destinatario_id", nullable = false)
    private Long destinatarioId;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(name = "medio", nullable = false, length = 50)
    private TipoMedio medio;

    @Column(name = "contacto", nullable = false)
    private String contacto;

    public Contacto(
            TipoDestinatario destinatarioTipo,
            Long destinatarioId,
            String nombre,
            TipoMedio medio,
            String contacto) {
        if (destinatarioTipo == null || destinatarioId == null || destinatarioId <= 0) {
            throw new BusinessRuleException("La identidad del destinatario es obligatoria");
        }
        this.destinatarioTipo = destinatarioTipo;
        this.destinatarioId = destinatarioId;
        actualizarDatos(nombre, medio, contacto);
    }

    public void actualizarDatos(String nombre, TipoMedio medio, String contacto) {
        if (nombre == null || nombre.isBlank()) {
            throw new BusinessRuleException("El nombre del contacto no puede estar vacío");
        }
        if (medio == null || contacto == null || contacto.isBlank()) {
            throw new BusinessRuleException("El medio y el valor del contacto son obligatorios");
        }
        this.nombre = nombre;
        this.medio = medio;
        this.contacto = contacto;
    }
}
