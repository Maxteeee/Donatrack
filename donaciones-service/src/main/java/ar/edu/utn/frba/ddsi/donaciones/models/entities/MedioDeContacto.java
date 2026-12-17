package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoMedio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor
@Entity
@Table(name = "medio_de_contacto")
public class MedioDeContacto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @EqualsAndHashCode.Include
    @Column(nullable = false, name = "valor")
    private String valor;

    @EqualsAndHashCode.Include
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "tipo_medio")
    private TipoMedio tipo;

    @Column(name = "es_default", nullable = false)
    private boolean esDefault;

    public MedioDeContacto(String valor, TipoMedio tipo) {
        this(valor, tipo, false);
    }

    public MedioDeContacto(String valor, TipoMedio tipo, boolean esDefault) {
        this.valor = valor;
        this.tipo = tipo;
        this.esDefault = esDefault;
    }
}
