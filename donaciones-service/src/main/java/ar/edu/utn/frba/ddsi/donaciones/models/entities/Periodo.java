package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoPeriodo;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@AllArgsConstructor
@NoArgsConstructor
@Embeddable
public class Periodo {

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_periodo")
    private TipoPeriodo tipo;

    @Column(name = "cantidad_periodo")
    private Integer cantidad;

    public LocalDate sumarA(LocalDate fecha) {
        return switch (tipo) {
            case DIA -> fecha.plusDays(cantidad);
            case SEMANA -> fecha.plusWeeks(cantidad);
            case MES -> fecha.plusMonths(cantidad);
            case ANIO -> fecha.plusYears(cantidad);
        };
    }
}
