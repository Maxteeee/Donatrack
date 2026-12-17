package ar.edu.utn.frba.ddsi.donaciones.models.entities.importaciones;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
        name = "importaciones",
        indexes = {
            @Index(name = "idx_importaciones_fecha", columnList = "creada_en,id"),
            @Index(name = "idx_importaciones_estado", columnList = "estado")
        })
@Getter
@Setter
public class Importacion {
    @Id private UUID id = UUID.randomUUID();

    @Column(nullable = false, length = 255)
    private String nombre;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] contenido;

    @Column(nullable = false, length = 32)
    private String estado = "PENDIENTE";

    @Column(name = "creada_en", nullable = false)
    private Instant creadaEn = Instant.now();

    @Column(name = "finalizada_en")
    private Instant finalizadaEn;

    @Column(name = "ultimo_registro", nullable = false)
    private long ultimoRegistro;

    @Column(name = "lectura_terminada", nullable = false)
    private boolean lecturaTerminada;

    @Column(nullable = false)
    private long completos;

    @Column(nullable = false)
    private long errores;

    @Column(nullable = false)
    private long duplicados;

    @Column(nullable = false)
    private long pendientes;

    @Column(name = "error_general", length = 255)
    private String errorGeneral;
}
