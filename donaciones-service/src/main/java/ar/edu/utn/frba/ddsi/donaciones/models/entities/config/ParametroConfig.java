package ar.edu.utn.frba.ddsi.donaciones.models.entities.config;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "parametro_config")
public class ParametroConfig {

    @Id
    @Column(nullable = false, unique = true, length = 100)
    private String clave;

    @Column(nullable = false, length = 500)
    private String valor;

    @Column(length = 500)
    private String descripcion;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ParametroConfig(String clave, String valor, String descripcion) {
        if (clave == null || clave.isBlank())
            throw new IllegalArgumentException("La clave es obligatoria.");
        if (valor == null || valor.isBlank())
            throw new IllegalArgumentException("El valor es obligatorio.");
        this.clave = clave;
        this.valor = valor;
        this.descripcion = descripcion;
    }

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = LocalDateTime.now();
    }
}
