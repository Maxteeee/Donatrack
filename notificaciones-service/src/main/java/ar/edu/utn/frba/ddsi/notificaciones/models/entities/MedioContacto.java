package ar.edu.utn.frba.ddsi.notificaciones.models.entities;

import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "medio_contacto")
@Getter
@Setter
@NoArgsConstructor
public class MedioContacto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoMedio tipo;

    @Column(name = "valor", nullable = false)
    private String valor;

    public MedioContacto(TipoMedio tipo, String valor) {
        if (tipo == null) {
            throw new BusinessRuleException("El tipo de medio no puede ser nulo");
        }
        if (valor == null || valor.isBlank()) {
            throw new BusinessRuleException(
                    "El valor del contacto (teléfono/mail) no puede estar vacío");
        }

        this.tipo = tipo;
        this.valor = valor;
    }
}
