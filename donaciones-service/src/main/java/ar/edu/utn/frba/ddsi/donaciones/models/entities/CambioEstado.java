package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "cambio_estado")
public class CambioEstado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "estado_anterior")
    private String estadoAnterior;

    @Column(nullable = false, name = "estado_nuevo")
    private String estadoNuevo;

    @Column(nullable = false, name = "fecha")
    private LocalDateTime fecha;

    @Column(nullable = false, name = "motivo")
    private String motivo;
}
