package ar.edu.utn.frba.ddsi.donaciones.models.entities.importaciones;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
        name = "importacion_filas",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_importacion_registro",
                        columnNames = {"importacion_id", "numero_registro"}),
        indexes =
                @Index(
                        name = "idx_filas_pendientes",
                        columnList = "importacion_id,estado,proximo_intento,lote,etapa"))
@Getter
@Setter
public class ImportacionFila {
    @Id private UUID id = UUID.randomUUID();

    @Column(name = "importacion_id", nullable = false)
    private UUID importacionId;

    @Column(name = "numero_registro", nullable = false)
    private long numeroRegistro;

    @Column(nullable = false)
    private long lote;

    @Column(name = "donante_id")
    private Long donanteId;

    @Column(name = "usuario_auth_id")
    private Long usuarioAuthId;

    private String email;
    private String nombre;
    private String rol;

    @Column(name = "tipo_documento")
    private String tipoDocumento;

    private String documento;

    @Column(nullable = false, length = 32)
    private String etapa = "CREAR_CUENTA";

    @Column(nullable = false, length = 32)
    private String estado = "PENDIENTE";

    @Column(nullable = false)
    private int intentos;

    @Column(name = "proximo_intento", nullable = false)
    private Instant proximoIntento = Instant.EPOCH;

    @Column(name = "ultimo_error", length = 500)
    private String ultimoError;

    public String clave() {
        return "csv:" + id;
    }
}
